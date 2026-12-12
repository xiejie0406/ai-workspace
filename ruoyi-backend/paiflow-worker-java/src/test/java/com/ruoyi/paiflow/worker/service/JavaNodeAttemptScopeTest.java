package com.ruoyi.paiflow.worker.service;
import org.junit.jupiter.api.Test;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
class JavaNodeAttemptScopeTest {
 @Test void capturedOrdinalNeverAdoptsNextAttemptAndRestoresThreadContext()throws Exception{Callable<Integer> old;try(var scope=JavaNodeAttemptScope.open("n",0)){old=JavaNodeAttemptScope.capture(()->JavaNodeAttemptScope.ordinal("n"));}try(var scope=JavaNodeAttemptScope.open("n",1)){assertEquals(0,old.call());assertEquals(1,JavaNodeAttemptScope.ordinal("n"));}assertEquals(0,JavaNodeAttemptScope.ordinal("n"));}
 @Test void closedTimedOutAttemptCannotWriteOutputsOrClaimAnotherNode(){try(var scope=JavaNodeAttemptScope.open("n",0)){assertThrows(WorkerException.class,()->JavaNodeAttemptScope.ordinal("other"));JavaNodeAttemptScope.invalidate();assertThrows(WorkerException.class,()->JavaNodeAttemptScope.write(()->fail("late output")));}}
 @Test void timeoutBeforeRegistrationCannotAppearAsNoCallThenDispatchLater()throws Exception{var entered=new CountDownLatch(1);var proceed=new CountDownLatch(1);var registrations=new java.util.concurrent.atomic.AtomicInteger();try(var pool=Executors.newSingleThreadExecutor();var scope=JavaNodeAttemptScope.open("n",0)){var future=pool.submit(JavaNodeAttemptScope.capture(()->{entered.countDown();if(!proceed.await(2,TimeUnit.SECONDS))throw new IllegalStateException("fixture barrier");return JavaNodeAttemptScope.admit(registrations::incrementAndGet);}));assertTrue(entered.await(2,TimeUnit.SECONDS));JavaNodeAttemptScope.invalidate();proceed.countDown();var failure=assertThrows(ExecutionException.class,()->future.get(2,TimeUnit.SECONDS));assertInstanceOf(WorkerException.class,failure.getCause());assertEquals(0,registrations.get());}}
}
