package com.ruoyi.mixun.integration;
import com.ruoyi.mixun.model.NearbyTalk;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import static org.junit.jupiter.api.Assertions.*;
class MixunVisibleTalkPagerTest {
    NearbyTalk row(long id,boolean visible){var t=new NearbyTalk();t.setId(id);t.setOnlyOneself(visible?0:1);return t;}
    BiFunction<Integer,Integer,List<NearbyTalk>> source(List<NearbyTalk> all){return (p,n)->all.subList(Math.min((p-1)*n,all.size()),Math.min(p*n,all.size()));}
    boolean visible(NearbyTalk t){return t.getOnlyOneself()==0;}
    @Test void tenPrivateRowsCannotHideTheFollowingPublicRow(){
        var rows=new ArrayList<NearbyTalk>();for(int i=0;i<10;i++)rows.add(row(i+1,false));rows.add(row(11,true));
        var result=MixunVisibleTalkPager.page(1,10,source(rows),this::visible);
        assertEquals(List.of(11L),result.stream().map(NearbyTalk::getId).toList());
    }
    @Test void visiblePagesCrossCandidateBatchesWithoutDuplicatesOrOmissions(){
        var rows=new ArrayList<NearbyTalk>();for(int i=1;i<=250;i++)rows.add(row(i,i%3==0));
        var first=MixunVisibleTalkPager.page(1,40,source(rows),this::visible);
        var second=MixunVisibleTalkPager.page(2,40,source(rows),this::visible);
        var actual=new ArrayList<Long>();first.forEach(t->actual.add(t.getId()));second.forEach(t->actual.add(t.getId()));
        assertEquals(rows.stream().filter(this::visible).limit(80).map(NearbyTalk::getId).toList(),actual);
        assertEquals(80,new HashSet<>(actual).size());
    }
    @Test void appendedSearchCandidatesAreDeduplicatedBeforeVisibleSlicing(){
        var rows=new ArrayList<NearbyTalk>();for(int i=1;i<=120;i++)rows.add(row(i,true));
        var raw=source(rows);
        BiFunction<Integer,Integer,List<NearbyTalk>> fetch=(p,n)->{var batch=new ArrayList<>(raw.apply(p,n));if(p==1)batch.add(0,rows.get(1));return batch;};
        var first=MixunVisibleTalkPager.page(1,50,fetch,this::visible);
        var second=MixunVisibleTalkPager.page(2,50,fetch,this::visible);
        var ids=new ArrayList<Long>();first.forEach(t->ids.add(t.getId()));second.forEach(t->ids.add(t.getId()));
        assertEquals(100,new HashSet<>(ids).size());assertEquals(2L,ids.get(0));
        assertTrue(ids.contains(1L));assertEquals(100,ids.size());
    }
    @Test void invalidAndZeroBoundsNeverQueryAndEmptySourceIsARealEmptyPage(){
        var calls=new AtomicInteger();BiFunction<Integer,Integer,List<NearbyTalk>> fetch=(p,n)->{calls.incrementAndGet();return List.of();};
        for(int[] b:new int[][]{{0,10},{-1,10},{101,10},{1,0},{1,51}})assertThrows(RuntimeException.class,()->MixunVisibleTalkPager.page(b[0],b[1],fetch,this::visible));
        assertEquals(0,calls.get());assertTrue(MixunVisibleTalkPager.page(1,10,fetch,this::visible).isEmpty());assertEquals(1,calls.get());
    }
    @Test void maximumValidPageAndSizeReturnTheCorrectLastFifty(){
        var rows=new ArrayList<NearbyTalk>();for(int i=1;i<=5000;i++)rows.add(row(i,true));
        var page=MixunVisibleTalkPager.page(100,50,source(rows),this::visible);
        assertEquals(50,page.size());assertEquals(4951L,page.get(0).getId());assertEquals(5000L,page.get(49).getId());
    }
    @Test void safetyCapIsExplicitFailureRatherThanFalseEmptyOrShortEndPage(){
        var rows=new ArrayList<NearbyTalk>();for(int i=1;i<=5000;i++)rows.add(row(i,false));rows.add(row(5001,true));
        var calls=new AtomicInteger();var raw=source(rows);
        var error=assertThrows(RuntimeException.class,()->MixunVisibleTalkPager.page(1,10,(p,n)->{calls.incrementAndGet();return raw.apply(p,n);},this::visible));
        assertTrue(error.getMessage().contains("5000"));assertEquals(50,calls.get());
    }
}
