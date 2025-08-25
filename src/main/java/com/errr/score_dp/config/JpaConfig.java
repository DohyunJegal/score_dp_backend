package com.errr.score_dp.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaAuditing
@EnableJpaRepositories(basePackages = {
    "com.errr.score_dp.user.repository",
    "com.errr.score_dp.song.repository"
})
public class JpaConfig {
}