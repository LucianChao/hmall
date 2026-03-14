package com.hmall.search.es;

import cn.hutool.json.JSONUtil;
import com.hmall.search.domain.po.ItemDoc;
import org.apache.http.HttpHost;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.aggregations.Aggregation;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.Aggregations;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.metrics.Stats;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightField;
import org.elasticsearch.search.sort.SortOrder;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class SearchTest {

    private RestHighLevelClient client;
    public static final String INDEX_NAME = "items";

    @BeforeEach
    public void init() {
        client = new RestHighLevelClient(
                RestClient.builder(
                        HttpHost.create("http://127.0.0.1:9200")
                )
        );
    }

    @AfterEach
    public void close() throws IOException {
        client.close();
    }

    //     测试match_all
    @Test
    public void testMatchAll() throws Exception {
        //     创建请求对象
        SearchRequest searchRequest = new SearchRequest(INDEX_NAME);
        //     设置请求参数
        searchRequest.source().query(QueryBuilders.matchAllQuery());
        //     发送请求并获取结果
        SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
        //     解析响应结果
        handleResponse(searchResponse);
    }

    //     测试match
    @Test
    public void testMatch() throws Exception {
        //     创建请求对象
        SearchRequest searchRequest = new SearchRequest(INDEX_NAME);
        //     设置请求参数
        searchRequest.source().query(QueryBuilders.matchQuery("name", "小米"));
        //     发送请求并获取结果
        SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
        handleResponse(searchResponse);
    }

    //     测试multi match
    @Test
    public void testMultiMatch() throws Exception {
        //     创建请求对象
        SearchRequest searchRequest = new SearchRequest(INDEX_NAME);
        //     设置请求参数
        searchRequest.source().query(QueryBuilders.multiMatchQuery("脱脂牛奶", "name", "category"));
        //     发送请求并获取结果
        SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
        handleResponse(searchResponse);
    }

    //     测试term
    @Test
    public void testTerm() throws Exception {
        //     创建请求对象
        SearchRequest searchRequest = new SearchRequest(INDEX_NAME);
        //     设置请求参数
        searchRequest.source().query(QueryBuilders.termQuery("category", "牛奶"));
        //     发送请求并获取结果
        SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
        handleResponse(searchResponse);
    }

    //     测试range
    @Test
    public void testRange() throws Exception {
        //     创建请求对象
        SearchRequest searchRequest = new SearchRequest(INDEX_NAME);
        //     设置请求参数
        searchRequest.source().query(QueryBuilders.rangeQuery("price").lte(150).gte(100));
        //     发送请求并获取结果
        SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
        handleResponse(searchResponse);
    }

    //     测试bool
    @Test
    public void testBool() throws Exception {
        //     创建请求对象
        SearchRequest searchRequest = new SearchRequest(INDEX_NAME);
        //     设置请求参数
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        // 搜索关键字为手机
        boolQueryBuilder.must(QueryBuilders.matchQuery("name", "脱脂牛奶"));
        // 品牌为德亚
        boolQueryBuilder.filter(QueryBuilders.termQuery("brand", "德亚"));
        // 价格为300以下
        boolQueryBuilder.filter(QueryBuilders.rangeQuery("price").lte(30000));
        searchRequest.source().query(boolQueryBuilder);
        //     发送请求并获取结果
        SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
        handleResponse(searchResponse);
    }

    //     测试排序和分页
    @Test
    public void testSortAndPage() throws Exception {
        //     创建请求对象
        SearchRequest searchRequest = new SearchRequest(INDEX_NAME);
        //     设置请求参数
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        // 搜索关键字为手机
        boolQueryBuilder.must(QueryBuilders.matchQuery("name", "脱脂牛奶"));
        // 品牌为德亚
        boolQueryBuilder.filter(QueryBuilders.termQuery("brand", "德亚"));
        // 价格为300以下
        boolQueryBuilder.filter(QueryBuilders.rangeQuery("price").lte(30000));
        searchRequest.source().query(boolQueryBuilder);

        // 排序
        searchRequest.source().sort("price", SortOrder.DESC);
        // 分页
        searchRequest.source().from(0).size(5);
        //     发送请求并获取结果
        SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
        handleResponse(searchResponse);
    }

    private static void handleResponse(@NotNull SearchResponse searchResponse) {
        //     解析响应结果
        SearchHits searchHits = searchResponse.getHits();
        //     复合本次搜索的总记录数（最多10000）
        long total = searchHits.getTotalHits().value;
        System.out.println("本次搜索命中的总文档数" + total);
        SearchHit[] hits = searchHits.getHits();
        if (hits != null && hits.length > 0) {
            for (SearchHit hit : hits) {
                String jsonStr = hit.getSourceAsString();
                ItemDoc itemDoc = JSONUtil.toBean(jsonStr, ItemDoc.class);

                // 获取高亮标题
                Map<String, HighlightField> highlightFields = hit.getHighlightFields();
                if (highlightFields != null && highlightFields.containsKey("name")) {
                    HighlightField highlightField = highlightFields.get("name");
                    String highlightName = highlightField.fragments()[0].string();
                    itemDoc.setName(highlightName);
                }

                System.out.println(itemDoc);
            }
        }
    }

    // 高亮测试
    @Test
    public void testHighlight() throws Exception {
        SearchRequest searchRequest = new SearchRequest(INDEX_NAME);
        searchRequest.source().query(QueryBuilders.matchQuery("name", "小米"));

        //     设置高亮
        searchRequest.source().highlighter(
                SearchSourceBuilder.highlight()
                        .field("name")
                        .preTags("<em>")
                        .postTags("</em>")
        );

        //     发起请求
        SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);

        //     解析响应结果
        handleResponse(searchResponse);
    }

    //     聚合统计
    @Test
    public void testAggs() throws Exception {
        SearchRequest searchRequest = new SearchRequest(INDEX_NAME);
        searchRequest.source().query(QueryBuilders.termQuery("category", "手机"));
        searchRequest.source().size(0); // 不返回文档
        // 设置品牌的聚合统计
        searchRequest.source().aggregation(
                AggregationBuilders.terms("brand_agg").field("brand").size(20)
                        .subAggregation(
                                AggregationBuilders.stats("stat_metric").field("price")
                        )

        );
        SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);

        //     解析聚合统计结果
        Aggregations aggregations = searchResponse.getAggregations();
        Terms brandAgg = aggregations.get("brand_agg");
        if (brandAgg != null) {
            List<? extends Terms.Bucket> buckets = brandAgg.getBuckets();
            for (Terms.Bucket bucket : buckets) {
                System.out.println("----------------------------------");
                System.out.println(bucket.getKeyAsString()+":"+bucket.getDocCount());
                Aggregations statAgg = bucket.getAggregations();
                Stats statMetric = statAgg.get("stat_metric");
                System.out.println("平均价格："+statMetric.getAvg());
                System.out.println("最大价格："+statMetric.getMax());
                System.out.println("最小价格："+statMetric.getMin());
            }
        }
    }
}
