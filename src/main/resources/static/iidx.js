const CURRENT_IIDX_VERSION = 33; // Sparkle Shower

const IIDXSeriesCrawler = {

    // 시작 함수 - 사용자 정보 가져오고 시작
    start: async function () {
        // 사용자 정보 UI 표시
        this.createUserInfoUI();

        try {
            // 사용자 정보 가져오기
            const userInfo = await this.fetchUserInfo();
            this.displayUserInfo(userInfo);
        } catch (error) {
            console.error('Failed to fetch user info:', error);
            this.displayUserInfoError('사용자 정보를 가져올 수 없습니다.');
        }
    },

    // 사용자 정보 가져오기
    fetchUserInfo: async function () {
        const statusUrl = `https://p.eagate.573.jp/game/2dx/${CURRENT_IIDX_VERSION}/djdata/status.html`;

        console.log('Fetching user info...');

        const response = await fetch(statusUrl, {
            method: 'GET',
            credentials: 'include'
        });

        if (!response.ok) {
            throw new Error(`HTTP ${response.status}: ${response.statusText}`);
        }

        const htmlText = await response.text();
        return this.parseUserInfo(htmlText);
    },

    // 사용자 정보 파싱
    parseUserInfo: function (htmlText) {
        const parser = new DOMParser();
        const doc = parser.parseFromString(htmlText, 'text/html');

        const userInfo = {
            djName: null,
            iidxId: null,
            dpRank: null
        };

        try {
            // 테이블에서 기본 정보 추출
            const table = doc.querySelector('table');
            if (table) {
                const rows = table.querySelectorAll('tr');
                rows.forEach(row => {
                    const cells = row.querySelectorAll('td');
                    if (cells.length >= 2) {
                        const label = cells[0].textContent.trim();
                        const value = cells[1].textContent.trim();

                        switch (label) {
                            case 'DJ NAME':
                                userInfo.djName = value;
                                break;
                            case 'IIDX ID':
                                userInfo.iidxId = value;
                                break;
                        }
                    }
                });
            }

            // 段位認定 정보 추출 - "段位認定" 텍스트를 가진 dj-rank div 찾기
            const djRankDivs = doc.querySelectorAll('.dj-rank');
            djRankDivs.forEach(djRankDiv => {
                const catName = djRankDiv.querySelector('.cat-name');
                if (catName && catName.textContent.trim() === '段位認定') {
                    const rankCats = djRankDiv.querySelectorAll('.rank-cat');
                    rankCats.forEach(rankCat => {
                        const divs = rankCat.querySelectorAll('div');
                        if (divs.length >= 2) {
                            const type = divs[0].textContent.trim();
                            const rank = divs[1].textContent.trim();

                            if (type.includes('DP')) {
                                userInfo.dpRank = rank;
                            }
                        }
                    });
                }
            });

        } catch (error) {
            console.error('Error parsing user info:', error);
        }

        // 로그인 상태 확인
        if (!userInfo.djName || !userInfo.iidxId) {
            throw new Error('로그인이 필요합니다. 로그인 후 다시 시도해주세요.');
        }

        return userInfo;
    },

    // 모든 버전 데이터 수집
    crawlAllVersions: async function (userInfo) {
        const allData = {
            userInfo: userInfo,
            songs: [],
            versions: [],
            extractedAt: new Date().toISOString(),
            totalVersions: CURRENT_IIDX_VERSION,
            processedVersions: 0,
            errors: []
        };

        // 진행 상황 표시 UI로 변경
        this.showProgressUI();
        this.updateProgress('Starting crawl...', 0, CURRENT_IIDX_VERSION);

        try {
            // (최신 버전 - 1)부터 0까지 모든 버전 처리
            for (let versionId = CURRENT_IIDX_VERSION - 1; versionId >= 0; versionId--) {
                try {
                    const versionName = this.getVersionName(versionId);
                    console.log(`\nProcessing version ${versionId + 1}: ${versionName}`);
                    this.updateProgress(`Processing ${versionName}...`, CURRENT_IIDX_VERSION - 1 - versionId, CURRENT_IIDX_VERSION);

                    // 해당 버전의 데이터 가져오기
                    const versionData = await this.fetchVersionData(versionId, versionName);

                    if (versionData && versionData.songs.length > 0) {
                        // 이미 파싱 단계에서 score > 0인 난이도만 추가됨
                        allData.versions.push(versionData);
                        allData.songs = allData.songs.concat(versionData.songs);
                        allData.processedVersions++;

                        console.log(`✅ Added ${versionData.songs.length} played songs from ${versionName}`);
                        this.updateProgress(`✅ ${versionName}: ${versionData.songs.length} songs`, CURRENT_IIDX_VERSION - 1 - versionId + 1, CURRENT_IIDX_VERSION);
                    } else {
                        console.log(`No data found for ${versionName}`);
                        this.updateProgress(`${versionName}: No data`, CURRENT_IIDX_VERSION - 1 - versionId + 1, CURRENT_IIDX_VERSION);
                    }

                    // 서버 부하 방지를 위한 대기 (0.5초)
                    await this.delay(500);

                } catch (error) {
                    console.error(`Error processing version ${versionId}:`, error);
                    allData.errors.push(`Version ${versionId}: ${error.message}`);
                    this.updateProgress(`Version ${versionId} failed`, CURRENT_IIDX_VERSION - 1 - versionId + 1, CURRENT_IIDX_VERSION);
                }
            }

        } catch (error) {
            console.error('Fatal error during crawling:', error);
            allData.errors.push(`Fatal: ${error.message}`);
        }

        // 완료 처리
        this.updateProgress('Crawling completed!', CURRENT_IIDX_VERSION, CURRENT_IIDX_VERSION);
        console.log(`\nCrawling completed!`);
        console.log(`Total songs: ${allData.songs.length}`);
        console.log(`Errors: ${allData.errors.length}`);

        // 결과 표시
        setTimeout(async () => {
            await this.displayResults(allData);
        }, 2000);

        return allData;
    },

    // 특정 버전의 데이터 가져오기
    fetchVersionData: async function (versionId, versionName) {
        try {
            const baseUrl = `https://p.eagate.573.jp/game/2dx/${CURRENT_IIDX_VERSION}/djdata/music/series.html`;

            // POST 요청을 위한 폼 데이터 준비
            const formData = new FormData();
            formData.append('list', versionId.toString());
            formData.append('play_style', '1'); // DP
            formData.append('s', '1');
            formData.append('rival', '');

            // AJAX 요청으로 해당 버전 페이지 가져오기
            const response = await fetch(baseUrl, {
                method: 'POST',
                body: formData,
                headers: {
                    'Referer': window.location.href,
                    'User-Agent': navigator.userAgent
                },
                credentials: 'include' // 쿠키 포함
            });

            if (!response.ok) {
                throw new Error(`HTTP ${response.status}: ${response.statusText}`);
            }

            const htmlText = await response.text();

            // HTML에서 데이터 추출
            const versionData = this.parseSeriesHTML(htmlText, versionId, versionName);

            return versionData;

        } catch (error) {
            console.error(`Failed to fetch data for version ${versionId}:`, error);
            throw error;
        }
    },

    // series.html HTML 파싱
    parseSeriesHTML: function (htmlText, versionId, versionName) {
        // 임시 DOM 파서 생성
        const parser = new DOMParser();
        const doc = parser.parseFromString(htmlText, 'text/html');

        const versionData = {
            versionNo: this.getVersionNumber(versionName),
            versionName: versionName,
            songs: [],
            extractedAt: new Date().toISOString()
        };

        try {
            // ALL 탭 데이터 찾기 (series-all 클래스)
            const seriesAllDiv = doc.querySelector('.series-all');
            if (!seriesAllDiv) {
                console.warn(`No .series-all div found for version ${versionId}`);

                // 대안: series-tab 중 마지막 것 찾기
                const seriesTabs = doc.querySelectorAll('.series-tab');
                if (seriesTabs.length > 0) {
                    const lastTab = seriesTabs[seriesTabs.length - 1];
                    const allDiv = lastTab.querySelector('.series-all');
                    if (allDiv) {
                        return this.extractDataFromAllTab(allDiv, versionData);
                    }
                }

                console.warn(`No ALL tab found for version ${versionId}`);
                return versionData;
            }

            return this.extractDataFromAllTab(seriesAllDiv, versionData);

        } catch (error) {
            console.error(`Error parsing HTML for version ${versionId}:`, error);
            return versionData;
        }
    },

    // ALL 탭에서 데이터 추출
    extractDataFromAllTab: function (allTabDiv, versionData) {
        const table = allTabDiv.querySelector('table');
        if (!table) {
            console.warn(`No table found in ALL tab for version ${versionData.versionId}`);
            return versionData;
        }

        const rows = table.querySelectorAll('tr');

        rows.forEach((row, rowIndex) => {
            try {
                // 헤더 행 스킵
                if (row.querySelector('th')) return;

                const cells = row.querySelectorAll('td');
                if (cells.length === 0) return;

                // 곡 제목 추출
                const titleLink = cells[0].querySelector('a.music_info');
                if (!titleLink) return;

                const title = titleLink.textContent.trim();
                if (!title) return;

                // series-info div에서 각 난이도별 데이터 추출
                const seriesInfo = cells[0].querySelector('.series-info');
                if (!seriesInfo) return;

                const scoreCells = seriesInfo.querySelectorAll('.score-cel');

                scoreCells.forEach((scoreCell, cellIndex) => {
                    try {
                        // 난이도 정보
                        const difficultySpan = scoreCell.querySelector('span');
                        if (!difficultySpan) return;

                        const difficulty = difficultySpan.textContent.trim().toUpperCase();

                        // HYPER, ANOTHER, LEGGENDARIA만 추출
                        if (!['HYPER', 'ANOTHER', 'LEGGENDARIA'].includes(difficulty)) {
                            return;
                        }

                        // 이미지들에서 클리어 램프와 DJ 레벨 추출
                        const images = scoreCell.querySelectorAll('img');
                        let clearLamp = 'NO PLAY';
                        let djLevel = 'F';

                        images.forEach(img => {
                            const imgSrc = img.src;

                            // 클리어 램프 판별
                            if (imgSrc.includes('/score_icon/clflg')) {
                                const flagNum = imgSrc.match(/clflg(\d+)\.gif/);
                                if (flagNum) {
                                    const lampIndex = parseInt(flagNum[1]);
                                    const lamps = ['NO PLAY', 'FAILED', 'ASSIST CLEAR', 'EASY CLEAR', 'CLEAR', 'HARD CLEAR', 'EX HARD CLEAR', 'FULL COMBO'];
                                    clearLamp = lamps[lampIndex] || 'NO PLAY';
                                }
                            }

                            // DJ 레벨 판별
                            if (imgSrc.includes('/score_icon/') && !imgSrc.includes('clflg') && !imgSrc.includes('---.gif')) {
                                const levelMatch = imgSrc.match(/(AAA|AA|A|B|C|D|E|F)\.gif/);
                                if (levelMatch) {
                                    djLevel = levelMatch[1];
                                }
                            }
                        });

                        // 텍스트에서 점수 정보 추출
                        const textContent = scoreCell.textContent || scoreCell.innerText || '';
                        const lines = textContent.split(/[\n\r]+/)
                            .map(line => line.trim())
                            .filter(line => line && line !== difficulty);

                        let score = 0;
                        let pGreat = 0;

                        // 점수 라인 찾기 (숫자를 포함하는 라인)
                        for (let line of lines) {
                            const scoreMatch = line.match(/(\d+)/);
                            if (scoreMatch && parseInt(scoreMatch[1]) > 0) {
                                score = parseInt(scoreMatch[1]);

                                // 판정 정보 추출 (괄호 안의 숫자)
                                const judgmentMatch = line.match(/\((\d+)\/(\d+)\)/);
                                if (judgmentMatch) {
                                    pGreat = parseInt(judgmentMatch[1]);
                                }

                                break;
                            }
                        }

                        // NO PLAY이면서 score가 0인 경우만 제외
                        if (score > 0 || clearLamp !== 'NO PLAY') {
                            const songData = {
                                title: title,
                                versionNo: versionData.versionNo,
                                versionName: versionData.versionName,
                                difficulty: difficulty.toLowerCase(),
                                score: score,
                                djLevel: djLevel,
                                clearLamp: clearLamp,
                                pGreat: pGreat
                            };

                            versionData.songs.push(songData);
                        }
                    } catch (error) {
                        console.warn(`Failed to parse score cell for ${title}:`, error);
                    }
                });

            } catch (error) {
                console.warn(`Failed to parse row ${rowIndex}:`, error);
            }
        });

        return versionData;
    },

    // 버전 ID로 버전명 가져오기
    getVersionName: function (versionId) {
        const versionMap = {
            32: 'Sparkle Shower',
            31: 'Pinky Crush',
            30: 'EPOLIS',
            29: 'RESIDENT',
            28: 'CastHour',
            27: 'BISTROVER',
            26: 'HEROIC VERSE',
            25: 'Rootage',
            24: 'CANNON BALLERS',
            23: 'SINOBUZ',
            22: 'copula',
            21: 'PENDUAL',
            20: 'SPADA',
            19: 'tricoro',
            18: 'Lincle',
            17: 'Resort Anthem',
            16: 'SIRIUS',
            15: 'EMPRESS',
            14: 'DJ TROOPERS',
            13: 'GOLD',
            12: 'DistorteD',
            11: 'HAPPY SKY',
            10: 'IIDX RED',
            9: '10th style',
            8: '9th style',
            7: '8th style',
            6: '7th style',
            5: '6th style',
            4: '5th style',
            3: '4th style',
            2: '3rd style',
            1: '2nd style',
            0: '1st&substream'
        };

        return versionMap[versionId] || `Unknown (${versionId})`;
    },

    // 버전명을 번호로 변환
    getVersionNumber: function (versionName) {
        const normalized = versionName.toLowerCase().trim();

        if (normalized.includes('1st') || normalized.includes('substream')) return 1;
        if (normalized.includes('2nd')) return 2;
        if (normalized.includes('3rd')) return 3;
        if (normalized.includes('4th')) return 4;
        if (normalized.includes('5th')) return 5;
        if (normalized.includes('6th')) return 6;
        if (normalized.includes('7th')) return 7;
        if (normalized.includes('8th')) return 8;
        if (normalized.includes('9th')) return 9;
        if (normalized.includes('10th')) return 10;
        if (normalized.includes('red')) return 11;
        if (normalized.includes('happy sky')) return 12;
        if (normalized.includes('distorted')) return 13;
        if (normalized.includes('gold')) return 14;
        if (normalized.includes('dj troopers')) return 15;
        if (normalized.includes('empress')) return 16;
        if (normalized.includes('sirius')) return 17;
        if (normalized.includes('resort anthem')) return 18;
        if (normalized.includes('lincle')) return 19;
        if (normalized.includes('tricoro')) return 20;
        if (normalized.includes('spada')) return 21;
        if (normalized.includes('pendual')) return 22;
        if (normalized.includes('copula')) return 23;
        if (normalized.includes('sinobuz')) return 24;
        if (normalized.includes('cannon ballers')) return 25;
        if (normalized.includes('rootage')) return 26;
        if (normalized.includes('heroic verse')) return 27;
        if (normalized.includes('bistrover')) return 28;
        if (normalized.includes('casthour')) return 29;
        if (normalized.includes('resident')) return 30;
        if (normalized.includes('epolis')) return 31;
        if (normalized.includes('pinky crush')) return 32;
        if (normalized.includes('sparkle shower')) return 33;

        return versionId + 1; // 기본값
    },

    // 사용자 정보 UI 생성
    createUserInfoUI: function () {
        // 기존 UI 제거
        const existingUI = document.querySelector('.iidx-crawler-ui');
        if (existingUI) {
            existingUI.remove();
        }

        // 사용자 정보 UI 생성
        const uiDiv = document.createElement('div');
        uiDiv.className = 'iidx-crawler-ui';
        uiDiv.style.cssText = `
            position: fixed;
            top: 50%;
            left: 50%;
            transform: translate(-50%, -50%);
            width: 450px;
            padding: 25px;
            background: #2a2a2a;
            color: white;
            border-radius: 8px;
            box-shadow: 0 4px 20px rgba(0,0,0,0.3);
            border: 1px solid #444;
            z-index: 9999;
            font-family: Arial, sans-serif;
            font-size: 14px;
        `;

        uiDiv.innerHTML = `
            <h2 style="margin: 0 0 20px 0; color: #fff; text-align: center;">Data Crawler</h2>
            <div class="user-info-content">
                <div style="text-align: center; padding: 20px;">
                    <div style="font-size: 18px; margin-bottom: 10px;">사용자 정보 가져오는 중...</div>
                    <div class="loading-spinner" style="border: 3px solid rgba(255,255,255,0.3); border-top: 3px solid white; border-radius: 50%; width: 40px; height: 40px; animation: spin 1s linear infinite; margin: 20px auto;"></div>
                </div>
            </div>
            <button class="close-btn" style="position: absolute; top: 10px; right: 15px; background: none; border: none; color: white; font-size: 24px; cursor: pointer; opacity: 0.7;">×</button>
            <style>
                @keyframes spin {
                    0% { transform: rotate(0deg); }
                    100% { transform: rotate(360deg); }
                }
            </style>
        `;

        document.body.appendChild(uiDiv);

        // 닫기 버튼 이벤트
        uiDiv.querySelector('.close-btn').addEventListener('click', () => {
            uiDiv.remove();
        });
    },

    // 사용자 정보 표시
    displayUserInfo: function (userInfo) {
        const ui = document.querySelector('.iidx-crawler-ui');
        if (!ui) return;

        const contentDiv = ui.querySelector('.user-info-content');
        if (!contentDiv) return;

        contentDiv.innerHTML = `
            <div style="background: rgba(255,255,255,0.05); border-radius: 6px; padding: 20px; margin-bottom: 20px; border: 1px solid #555;">
                <h3 style="margin: 0 0 15px 0; color: #fff; text-align: center;">사용자 정보</h3>
                <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-bottom: 15px;">
                    <div><strong>DJ NAME:</strong></div>
                    <div>${userInfo.djName || '정보 없음'}</div>
                    <div><strong>IIDX ID:</strong></div>
                    <div>${userInfo.iidxId || '정보 없음'}</div>
                </div>
                <div style="display: grid; grid-template-columns: 1fr; gap: 10px; padding-top: 15px; border-top: 1px solid #555;">
                    <div style="text-align: center;">
                        <div><strong>DP 단위</strong></div>
                        <div style="font-size: 18px; color: #ccc;">${userInfo.dpRank || '-'}</div>
                    </div>
                </div>
            </div>
            <div style="text-align: center;">
                <button class="start-crawl-btn" style="
                    background: #555;
                    color: white;
                    border: none;
                    padding: 12px 30px;
                    border-radius: 4px;
                    font-size: 16px;
                    cursor: pointer;
                    transition: background 0.2s ease;
                    margin-right: 10px;
                " onmouseover="this.style.background='#666';" onmouseout="this.style.background='#555';">
                    시작
                </button>
                <button class="cancel-btn" style="
                    background: #333;
                    color: white;
                    border: 1px solid #555;
                    padding: 12px 30px;
                    border-radius: 4px;
                    font-size: 16px;
                    cursor: pointer;
                    transition: background 0.2s ease;
                " onmouseover="this.style.background='#444';" onmouseout="this.style.background='#333';">
                    취소
                </button>
            </div>
        `;

        // 시작 버튼 이벤트
        contentDiv.querySelector('.start-crawl-btn').addEventListener('click', async () => {
            try {
                await this.crawlAllVersions(userInfo);
            } catch (error) {
                console.error('Crawling failed:', error);
            }
        });

        // 취소 버튼 이벤트
        contentDiv.querySelector('.cancel-btn').addEventListener('click', () => {
            ui.remove();
        });
    },

    // 사용자 정보 오류 표시
    displayUserInfoError: function (errorMessage) {
        const ui = document.querySelector('.iidx-crawler-ui');
        if (!ui) return;

        const contentDiv = ui.querySelector('.user-info-content');
        if (!contentDiv) return;

        contentDiv.innerHTML = `
            <div style="text-align: center; padding: 20px;">
                <div style="font-size: 18px; margin-bottom: 10px; color: #ff9999;">오류 발생</div>
                <div style="margin-bottom: 20px; opacity: 0.9;">${errorMessage}</div>
                <button class="retry-btn" style="
                    background: #555;
                    color: white;
                    border: none;
                    padding: 12px 30px;
                    border-radius: 4px;
                    font-size: 16px;
                    cursor: pointer;
                    transition: background 0.2s ease;
                    margin-right: 10px;
                " onmouseover="this.style.background='#666';" onmouseout="this.style.background='#555';">
                    다시 시도
                </button>
                <button class="close-error-btn" style="
                    background: #333;
                    color: white;
                    border: 1px solid #555;
                    padding: 12px 30px;
                    border-radius: 4px;
                    font-size: 16px;
                    cursor: pointer;
                    transition: background 0.2s ease;
                " onmouseover="this.style.background='#444';" onmouseout="this.style.background='#333';">
                    닫기
                </button>
            </div>
        `;

        // 다시 시도 버튼 이벤트
        contentDiv.querySelector('.retry-btn').addEventListener('click', () => {
            this.start();
        });

        // 닫기 버튼 이벤트
        contentDiv.querySelector('.close-error-btn').addEventListener('click', () => {
            ui.remove();
        });
    },

    // 진행 상황 UI로 전환
    showProgressUI: function () {
        const ui = document.querySelector('.iidx-crawler-ui');
        if (!ui) return;

        // 위치와 크기 조정
        ui.style.cssText = `
            position: fixed;
            top: 20px;
            right: 20px;
            width: 350px;
            padding: 20px;
            background: #2a2a2a;
            color: white;
            border-radius: 8px;
            box-shadow: 0 4px 20px rgba(0,0,0,0.3);
            border: 1px solid #444;
            z-index: 9999;
            font-family: Arial, sans-serif;
            font-size: 14px;
            transform: none;
        `;

        // 내용 변경
        const contentDiv = ui.querySelector('.user-info-content');
        if (contentDiv) {
            contentDiv.innerHTML = `
                <div class="progress-text" style="margin-bottom: 10px;">Initializing...</div>
                <div style="background: rgba(255,255,255,0.1); border-radius: 4px; height: 20px; overflow: hidden; margin-bottom: 10px; border: 1px solid #555;">
                    <div class="progress-bar" style="background: #666; height: 100%; width: 0%; transition: width 0.3s ease;"></div>
                </div>
                <div class="progress-count" style="text-align: center; font-size: 12px; opacity: 0.8;">0 / ${CURRENT_IIDX_VERSION}</div>
            `;
        }

        // 제목 변경
        const title = ui.querySelector('h2');
        if (title) {
            title.innerHTML = 'Data Crawler';
            title.style.margin = '0 0 15px 0';
            title.style.fontSize = '18px';
        }
    },

    // 진행 상황 업데이트
    updateProgress: function (message, current, total) {
        const ui = document.querySelector('.iidx-crawler-ui');
        if (!ui) return;

        const progressText = ui.querySelector('.progress-text');
        const progressBar = ui.querySelector('.progress-bar');
        const progressCount = ui.querySelector('.progress-count');

        if (progressText) progressText.textContent = message;
        if (progressBar) progressBar.style.width = `${(current / total) * 100}%`;
        if (progressCount) progressCount.textContent = `${current} / ${total}`;
    },

    // 진행 상황 애니메이션 시작
    startProgressAnimation: function (baseMessage) {
        const ui = document.querySelector('.iidx-crawler-ui');
        if (!ui) return;

        const progressText = ui.querySelector('.progress-text');
        if (!progressText) return;

        this.animationInterval = setInterval(() => {
            const dots = progressText.dataset.dots || '';
            let newDots = '';

            if (dots === '') newDots = '.';
            else if (dots === '.') newDots = '..';
            else if (dots === '..') newDots = '...';
            else newDots = '';

            progressText.dataset.dots = newDots;
            progressText.textContent = baseMessage + newDots;
        }, 500);

        // 초기 메시지 설정
        progressText.textContent = baseMessage;
        progressText.dataset.dots = '';
    },

    // 진행 상황 애니메이션 중지
    stopProgressAnimation: function () {
        if (this.animationInterval) {
            clearInterval(this.animationInterval);
            this.animationInterval = null;
        }
    },

    // 지연 함수
    delay: function (ms) {
        return new Promise(resolve => setTimeout(resolve, ms));
    },

    // 결과 출력
    displayResults: async function (allData) {
        // UI 업데이트
        this.updateProgress('Generating results...', 32, 32);

        console.log(`총 곡 수: ${allData.songs.length}개`);

        if (allData.errors.length > 0) {
            console.log('\\n오류 목록:');
            allData.errors.forEach((error, index) => {
                console.log(`  ${index + 1}. ${error}`);
            });
        }

        // 서버에 데이터 저장
        try {
            this.startProgressAnimation('Saving data to server');
            await this.saveDataToServer(allData);
            this.stopProgressAnimation();

            // UI 최종 업데이트
            setTimeout(() => {
                this.updateProgress(`Complete! ${allData.songs.length} songs saved to server`, CURRENT_IIDX_VERSION, CURRENT_IIDX_VERSION);
            }, 1000);
        } catch (error) {
            console.error('Failed to save data to server:', error);
            this.updateProgress(`Data collected but failed to save to server`, CURRENT_IIDX_VERSION, CURRENT_IIDX_VERSION);
        }

        return allData;
    },

    // 서버에 데이터 저장
    saveDataToServer: async function (allData) {
        const iidxId = allData.userInfo.iidxId;
        const baseUrl = 'https://scoredp.duckdns.org';
        const serverUrl = `${baseUrl}/api/update/${iidxId}`;

        console.log('Sending data to server...');

        // 먼저 업데이트 시도
        let response = await fetch(serverUrl, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(allData)
        });

        // 사용자가 없으면 등록 시도
        if (response.status === 400) {
            console.log('User not found, trying to register...');
            const registerUrl = `${baseUrl}/api/register/${iidxId}`;
            response = await fetch(registerUrl, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify(allData)
            });
        }

        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(`Server error: ${response.status} - ${errorText}`);
        }

        const result = await response.json();
        if (!result.success) {
            throw new Error(result.message || 'Unknown server error');
        }

        return result;
    }
};

// 전역 객체로 등록
window.IIDXSeriesCrawler = IIDXSeriesCrawler;

// 즉시 실행 (jQuery 스타일 호환)
(async function () {
    try {
        await IIDXSeriesCrawler.start();
    } catch (error) {
        console.error('Failed to start crawler:', error);
    }
})();