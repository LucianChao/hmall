package com.hmall.search.service.impl;

import cn.hutool.json.JSONUtil;
import com.hmall.api.client.ItemClient;
import com.hmall.api.dto.ItemDTO;
import com.hmall.common.utils.BeanUtils;
import com.hmall.search.domain.po.ItemDoc;
import com.hmall.search.service.ISearchService;
import org.apache.http.HttpHost;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.xcontent.XContentType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class SearchServiceImpl implements ISearchService {
    private final static String INDEX_NAME = "items";
    private RestHighLevelClient client;
    @Autowired
    private ItemClient itemClient;

    //通过构造函数注入RestHighLevelClient，创建RestHighLevelClient对象
    public SearchServiceImpl() {
        client = new RestHighLevelClient(RestClient.builder(HttpHost.create("http://127.0.0.1:9200")));
    }

    @Override
    public void saveItemByid(Long id) {
        try {
            //远程调用
            // 根据商品id查询商品信息并转换为itemDoc
            ItemDTO itemDTO = itemClient.queryItemByid(id);
            ItemDoc itemDoc = BeanUtils.copyBean(itemDTO, ItemDoc.class);
            String itemDocJsonStr = JSONUtil.toJsonStr(itemDoc);

            //创建请求对象
            IndexRequest request = new IndexRequest(INDEX_NAME).id(id.toString());
            //设置参数
            request.source(itemDocJsonStr, XContentType.JSON);
            //发送请求
            client.index(request, RequestOptions.DEFAULT);
        } catch (IOException e) {
            throw new RuntimeException("保存商品数据到es失败");
        }
    }

    @Override
    public void deleteItemById(Long id) {
        DeleteRequest request = new DeleteRequest(INDEX_NAME).id(id.toString());
        try {
            client.delete(request, RequestOptions.DEFAULT);
        } catch (IOException e) {
            throw new RuntimeException("删除商品数据失败");
        }
    }
}
