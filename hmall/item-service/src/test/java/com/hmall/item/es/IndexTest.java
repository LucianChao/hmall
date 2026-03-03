package com.hmall.item.es;

import org.apache.http.HttpHost;
import org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.client.indices.GetIndexRequest;
import org.elasticsearch.common.xcontent.XContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

public class IndexTest {
    // 索引库名称
    private static final String INDEX_NAME = "items";
    // 索引库映射结构
    private static final String MAPPING_TEMPLATE =
            "{\n" +
                    "    \"mappings\": {\n" +
                    "        \"properties\": {\n" +
                    "            \"id\":{\n" +
                    "                \"type\": \"keyword\"\n" +
                    "            },\n" +
                    "            \"name\":{\n" +
                    "                \"type\": \"text\",\n" +
                    "                \"analyzer\": \"ik_max_word\"\n" +
                    "            },\n" +
                    "            \"price\":{\n" +
                    "                \"type\": \"integer\"\n" +
                    "            },\n" +
                    "            \"stock\":{\n" +
                    "                 \"type\": \"integer\"\n" +
                    "            },\n" +
                    "            \"image\":{\n" +
                    "                \"type\": \"keyword\",\n" +
                    "                \"index\": false\n" +
                    "            },\n" +
                    "            \"category\":{\n" +
                    "                \"type\": \"keyword\"\n" +
                    "            },\n" +
                    "            \"brand\":{\n" +
                    "                \"type\": \"keyword\"\n" +
                    "            },\n" +
                    "            \"sold\":{\n" +
                    "                \"type\": \"integer\"\n" +
                    "            },\n" +
                    "            \"commentCount\":{\n" +
                    "                \"type\": \"integer\"\n" +
                    "            },\n" +
                    "            \"isAD\":{\n" +
                    "                \"type\": \"boolean\"\n" +
                    "            },\n" +
                    "            \"updateTime\":{\n" +
                    "                \"type\": \"date\"\n" +
                    "            }\n" +
                    "        }\n" +
                    "    }\n" +
                    "}";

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

    //     创建索引库 items
    @Test
    public void createIndex() throws IOException {
        //     1.创建请求对象；
        CreateIndexRequest request = new CreateIndexRequest(INDEX_NAME);
        //     2.设置请求参数
        request.source(MAPPING_TEMPLATE, XContentType.JSON);
        //     3.发送请求
        client.indices().create(request, RequestOptions.DEFAULT);
    }

    // 判断索引库是否存在
    @Test
    public void testExistIndex() throws IOException {
        //     1.创建请求对象
        GetIndexRequest request = new GetIndexRequest(INDEX_NAME);
        //     2.发送请求
        boolean exists = client.indices().exists(request, RequestOptions.DEFAULT);
        //     3.处理结果
        System.out.println(exists ? "索引存在" : "索引不存在");
    }

    //     删除索引库
    @Test
    public void testDeleteIndex() throws IOException {
        //     1.创建请求对象
        DeleteIndexRequest request = new DeleteIndexRequest(INDEX_NAME);
        //     2.发送请求
        client.indices().delete(request, RequestOptions.DEFAULT);
    }
}
