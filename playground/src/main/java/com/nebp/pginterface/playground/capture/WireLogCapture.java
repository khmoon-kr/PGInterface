package com.nebp.pginterface.playground.capture;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import com.nebp.pginterface.v2.core.http.RestClientLoggingInterceptor;
import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 요청 실행 스레드에서 {@link RestClientLoggingInterceptor}가 출력하는 마스킹된 HTTP 요청·응답·전송 오류 로그를
 * 수집해 플레이그라운드 화면으로 반환하는 캡처 컴포넌트입니다.
 */
@Component
public class WireLogCapture {

    private static final ThreadLocal<List<String>> BUFFER = new ThreadLocal<>();

    @PostConstruct
    public void registerAppender() {
        org.slf4j.Logger slf4jLogger = LoggerFactory.getLogger(RestClientLoggingInterceptor.class);
        if (slf4jLogger instanceof Logger logbackLogger) {
            ThreadLocalAppender appender = new ThreadLocalAppender();
            appender.setContext(logbackLogger.getLoggerContext());
            appender.setName("playgroundWireLogAppender");
            appender.start();
            logbackLogger.addAppender(appender);
        }
    }

    public void start() {
        BUFFER.set(new ArrayList<>());
    }

    public List<String> finish() {
        List<String> captured = BUFFER.get();
        BUFFER.remove();
        return (captured != null) ? List.copyOf(captured) : List.of();
    }

    private static final class ThreadLocalAppender extends AppenderBase<ILoggingEvent> {

        @Override
        protected void append(ILoggingEvent eventObject) {
            List<String> current = BUFFER.get();
            if (current != null && eventObject != null) {
                current.add("[" + eventObject.getLevel() + "] " + eventObject.getFormattedMessage());
            }
        }
    }
}
