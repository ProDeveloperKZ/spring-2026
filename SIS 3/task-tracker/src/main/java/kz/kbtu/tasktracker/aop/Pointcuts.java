package kz.kbtu.tasktracker.aop;

import org.aspectj.lang.annotation.Pointcut;

public final class Pointcuts {

    private Pointcuts() {
    }

    @Pointcut("within(kz.kbtu.tasktracker..*Service)")
    public void serviceLayer() {
    }
}

