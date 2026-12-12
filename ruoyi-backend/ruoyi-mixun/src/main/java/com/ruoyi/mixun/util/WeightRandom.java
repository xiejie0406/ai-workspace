package com.ruoyi.mixun.util;

import com.google.common.collect.Maps;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

public class WeightRandom {

    @Getter
    @Setter
    static class WeightElement {
        /**
         * 元素标记
         */
        private String key;
        /**
         * 元素权重
         */
        private Integer weight;
        /**
         * 权重对应随机数范围低线
         */
        private Integer thresholdLow;
        /**
         * 权重对应随机数范围高线
         */
        private Integer thresholdHigh;

        public WeightElement() {
        }

        public WeightElement(Integer weight) {
            this.key = weight.toString();
            this.weight = weight;
        }

        public WeightElement(String key, Integer weight) {
            this.key = key;
            this.weight = weight;
        }

        public String toString() {
            return "key:" + this.key + ", weight:" + this.weight + ", low:" + this.thresholdLow + ", high:" + this.thresholdHigh;
        }

    }

    private TreeMap<Integer, Object> treeMap = new TreeMap<>();
    private int weightSum = 0;

    public void initWeight(String[] tags, int[] weights) {
        for (int i = 0; i < weights.length; i++) {
            treeMap.put(weightSum, tags[i]);
            weightSum += weights[i];
        }
        System.out.println("初始化概率: " + treeMap);
    }

    public Object random() {
        Random random = new Random();
        int key = random.nextInt(weightSum);
        return treeMap.floorEntry(key).getValue();
    }

    public static void main(String[] args) {
        String[] tags = {"10%", "20%", "30%", "40%", "50%", "60%", "70%", "80%", "90%"};
        int[] weights = {2, 3, 5, 12, 13, 15, 15, 15, 20};
//        int[] weights = {100, 0, 0, 0, 0, 0, 0, 0, 0};


        Map<String, Integer> result = Maps.newTreeMap();
        for (String tag : tags) {
            result.put(tag, 0);
        }

        WeightRandom weightRandom = new WeightRandom();
        weightRandom.initWeight(tags, weights);

        final int times = 10000;
        for (int i = 0; i < times; i++) {
            String tag = (String) weightRandom.random();
            int count = result.get(tag);
            count += 1;
            result.put(tag, count);
        }
        System.out.println(result);
        for (Object key : result.keySet()) {
            System.out.println(key + "出现的概率: " + result.get(key) * 100 / (double) times + "%");
        }
    }

}
