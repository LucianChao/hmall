package com.hamll.item.es;

import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

public class IndexTest {
    // es的客户端对象，执行任何与es有关的操作，都需要这个对象
    private RestHighLevelClient client;

    // 创建es客户端对象
    @BeforeEach
    public void init() {
        client = new RestHighLevelClient(RestClient.builder(
                HttpHost.create("127.0.0.1:9200")
        ));
    }

    @Test
    public void testClient() {
        System.out.println(client);
    }

    @AfterEach
    public void close() throws IOException {
        // 关闭es客户端对象
        client.close();
    }
}
