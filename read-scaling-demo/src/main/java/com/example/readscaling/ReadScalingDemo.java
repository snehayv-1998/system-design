package com.example.readscaling;

public class ReadScalingDemo {
    public static void main(String[] args) throws InterruptedException {
        QueryAndPoolDemo.run();
        ReplicaRoutingDemo.run();
        CachingDemo.run();
        DenormalizationDemo.run();
        ShardingDemo.run();
    }
}
