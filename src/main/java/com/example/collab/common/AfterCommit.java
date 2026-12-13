package com.example.collab.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public final class AfterCommit {

    private static final Logger LOG = LoggerFactory.getLogger(AfterCommit.class);

    private AfterCommit() {
    }

    public static void run(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    safelyRun(action);
                }
            });
        } else {
            safelyRun(action);
        }
    }

    private static void safelyRun(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException exception) {
            LOG.warn("提交后的消息发送失败", exception);
        }
    }
}
