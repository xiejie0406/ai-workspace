package com.ruoyi.mixun.config.log;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * @author zhengweiping
 * @date 2021-09-06 16:04
 */
public class RateLimiter {
    /**
     * 次数
     */
    private int count;
    /**
     *多少毫秒一次
     */
    private long countTimeMillis;
    /**
     *令牌桶还有多少令牌
     */
    private AtomicInteger nowCount = new AtomicInteger(0);

    /**
     *标记装入令牌的时间
     */
    private AtomicLong startCountTimeMillis  = new AtomicLong(0);


    public RateLimiter(int count, TimeUnit timeUnit, int countTime) {
        this.count = count;
        this.countTimeMillis = timeUnit.toMillis(countTime);
    }

    private void checkInitCount() {
        if(startCountTimeMillis.get() == 0){
            startCountTimeMillis.compareAndSet(startCountTimeMillis.get(), System.currentTimeMillis() + countTimeMillis);
        }
        if (nowCount.get() < count) {
            return;
        }
        while (true) {
            //如果没有达到满则不设置初始值
            if (nowCount.get() < count) {
                return;
            }
            //令牌已经没了，单还没到结束时间，不刷新了
            if(startCountTimeMillis.get() >= System.currentTimeMillis()){
                return;
            }
            //把count设置成初始值0
            if (nowCount.compareAndSet(count, 0)) {
                //重新回到起点了，则标记一下结束的时间
                startCountTimeMillis.compareAndSet(startCountTimeMillis.get(), System.currentTimeMillis() + countTimeMillis);
                return;
            }
        }
    }


    public boolean tryAcquire() {
        checkInitCount();
        int i = nowCount.get();
        //满了
        if (i == count) {
            return false;
        }
        while (true) {
            //如果满了就返回失败
            if (i == count) {
                return false;
            }
            //一直加一操作，成功就返回成功
            if (nowCount.compareAndSet(i, i + 1)) {
                return true;
            }
            //失败了就看看要不要重新设置值
            checkInitCount();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        RateLimiter rateLimiter = new RateLimiter(3, TimeUnit.SECONDS,1);
        while(true){
            System.out.println( "时间：" + (System.currentTimeMillis()/1000)+ ",是否获取" + rateLimiter.tryAcquire());
            Thread.sleep(100);
        }


    }

}
