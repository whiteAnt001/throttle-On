package org.whiteant.throttleon.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/** 푸시 발송과 출발 전 알림 */
@Configuration
@EnableAsync
@EnableScheduling
public class TaskConfig {
}
