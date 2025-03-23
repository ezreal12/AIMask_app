/*
 * 2. LogUtil.java - 로깅 유틸리티
 */
package com.siusiu.screenshot.utils;

import android.util.Log;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class LogUtil {
    private static int sLogLevel = Constants.DEFAULT_LOG_LEVEL;
    private static boolean sLogToFile = false;
    private static File sLogFile = null;
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault());

    /**
     * 로그 레벨 설정
     * @param logLevel 설정할 로그 레벨
     */
    public static void setLogLevel(int logLevel) {
        sLogLevel = logLevel;
    }

    /**
     * 파일 로깅 설정
     * @param logToFile 파일 로깅 활성화 여부
     * @param logFile 로그를 저장할 파일 (null이면 기본 경로 사용)
     */
    public static void setLogToFile(boolean logToFile, File logFile) {
        sLogToFile = logToFile;
        sLogFile = logFile;
    }

    /**
     * VERBOSE 레벨 로그 출력
     * @param tag 로그 태그
     * @param message 로그 메시지
     */
    public static void v(String tag, String message) {
        if (sLogLevel <= Constants.LOG_LEVEL_VERBOSE) {
            Log.v(tag, message);
            logToFile("V", tag, message);
        }
    }

    /**
     * DEBUG 레벨 로그 출력
     * @param tag 로그 태그
     * @param message 로그 메시지
     */
    public static void d(String tag, String message) {
        if (sLogLevel <= Constants.LOG_LEVEL_DEBUG) {
            Log.d(tag, message);
            logToFile("D", tag, message);
        }
    }

    /**
     * INFO 레벨 로그 출력
     * @param tag 로그 태그
     * @param message 로그 메시지
     */
    public static void i(String tag, String message) {
        if (sLogLevel <= Constants.LOG_LEVEL_INFO) {
            Log.i(tag, message);
            logToFile("I", tag, message);
        }
    }

    /**
     * WARN 레벨 로그 출력
     * @param tag 로그 태그
     * @param message 로그 메시지
     */
    public static void w(String tag, String message) {
        if (sLogLevel <= Constants.LOG_LEVEL_WARN) {
            Log.w(tag, message);
            logToFile("W", tag, message);
        }
    }

    /**
     * ERROR 레벨 로그 출력
     * @param tag 로그 태그
     * @param message 로그 메시지
     */
    public static void e(String tag, String message) {
        if (sLogLevel <= Constants.LOG_LEVEL_ERROR) {
            Log.e(tag, message);
            logToFile("E", tag, message);
        }
    }

    /**
     * ERROR 레벨 로그 출력 (예외 포함)
     * @param tag 로그 태그
     * @param message 로그 메시지
     * @param throwable 예외 객체
     */
    public static void e(String tag, String message, Throwable throwable) {
        if (sLogLevel <= Constants.LOG_LEVEL_ERROR) {
            Log.e(tag, message, throwable);
            logToFile("E", tag, message + "\n" + Log.getStackTraceString(throwable));
        }
    }

    /**
     * 앱 태그를 사용한 간편 로그 출력
     */
    public static void v(String message) {
        v(Constants.LOG_TAG, message);
    }

    public static void d(String message) {
        d(Constants.LOG_TAG, message);
    }

    public static void i(String message) {
        i(Constants.LOG_TAG, message);
    }

    public static void w(String message) {
        w(Constants.LOG_TAG, message);
    }

    public static void e(String message) {
        e(Constants.LOG_TAG, message);
    }

    public static void e(String message, Throwable throwable) {
        e(Constants.LOG_TAG, message, throwable);
    }

    /**
     * 로그를 파일에 저장
     * @param level 로그 레벨
     * @param tag 로그 태그
     * @param message 로그 메시지
     */
    private static void logToFile(String level, String tag, String message) {
        if (!sLogToFile) return;

        try {
            if (sLogFile == null) {
                File logDir = StorageUtil.getAppDirectory();
                if (logDir == null) return;

                sLogFile = new File(logDir, "app_log.txt");
            }

            if (!sLogFile.exists()) {
                sLogFile.createNewFile();
            }

            FileWriter writer = new FileWriter(sLogFile, true);
            String timestamp = DATE_FORMAT.format(new Date());
            writer.append(timestamp)
                    .append(" ")
                    .append(level)
                    .append("/")
                    .append(tag)
                    .append(": ")
                    .append(message)
                    .append("\n");
            writer.close();
        } catch (IOException e) {
            Log.e(Constants.LOG_TAG, "Failed to write log to file: " + e.getMessage());
        }
    }

    /**
     * 로그 파일 지우기
     */
    public static void clearLogFile() {
        if (sLogFile != null && sLogFile.exists()) {
            try {
                new FileWriter(sLogFile, false).close();
                Log.i(Constants.LOG_TAG, "Log file cleared");
            } catch (IOException e) {
                Log.e(Constants.LOG_TAG, "Failed to clear log file: " + e.getMessage());
            }
        }
    }

    /**
     * 메모리 사용량 로깅
     */
    public static void logMemoryInfo() {
        if (sLogLevel <= Constants.LOG_LEVEL_DEBUG) {
            Runtime runtime = Runtime.getRuntime();
            long maxMemory = runtime.maxMemory() / 1024; // KB
            long totalMemory = runtime.totalMemory() / 1024; // KB
            long freeMemory = runtime.freeMemory() / 1024; // KB
            long usedMemory = totalMemory - freeMemory;

            Log.d(Constants.LOG_TAG, String.format(Locale.US,
                    "Memory Info: Used=%dKB, Free=%dKB, Total=%dKB, Max=%dKB",
                    usedMemory, freeMemory, totalMemory, maxMemory));
        }
    }
}