package com.hmall.item.es;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hmall.common.utils.BeanUtils;
import com.hmall.common.utils.CollUtils;
import com.hmall.item.domain.dto.ItemDoc;
import com.hmall.item.domain.po.Item;
import com.hmall.item.service.IItemService;
import org.apache.http.HttpHost;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.get.GetRequest;
import org.elasticsearch.action.get.GetResponse;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.xcontent.XContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.util.List;

// 如果有多个环境可以切换查询的话，那么通过properties属性来切换环境
@SpringBootTest(properties = "spring.profiles.active=local")
public class DocumentTest {

    @Autowired
    private IItemService itemService;

    // 索引库名称
    private static final String INDEX_NAME = "items";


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

    /**
     * 根据商品id查询mysql数据库中的商品，并将该商品保存到es
     */
    @Test
    public void testCreateIndex() throws IOException {
        //     1.根据商品id查询mysql数据库中的商品
        Item item = itemService.getById(317578L);
        //     2.将Item对象转换为es可以接收的对象ItemDoc
        ItemDoc itemDoc = BeanUtils.copyBean(item, ItemDoc.class);
        //     3.创建 创建文档 的请求对象
        IndexRequest request = new IndexRequest(INDEX_NAME).id(itemDoc.getId().toString());
        //     4. 设置请求参数
        String jsonStr = JSONUtil.toJsonStr(itemDoc);
        request.source(jsonStr, XContentType.JSON);
        //     5. 发送请求
        client.index(request, RequestOptions.DEFAULT);
    }

    //     查询文档
    @Test
    public void testGetDocument() throws IOException {
        GetRequest request = new GetRequest(INDEX_NAME).id("317578");
        GetResponse response = client.get(request, RequestOptions.DEFAULT);

        //     获取原插入数据
        String jsonStr = response.getSourceAsString();
        System.out.println(jsonStr);
    }

    //     更新文档
    @Test
    public void testUpdateDocument() throws IOException {
        // 创建请求对象
        UpdateRequest request = new UpdateRequest(INDEX_NAME, "317578");
        //     设置请求参数
        request.doc("name", "测试", "price", 100000);
        //     发送请求
        client.update(request, RequestOptions.DEFAULT);
    }

    //     删除文档
    @Test
    public void testDeleteDocument() throws IOException {
        DeleteRequest request = new DeleteRequest(INDEX_NAME, "317578");
        client.delete(request, RequestOptions.DEFAULT);
    }

    //     批量导入商品到es
    @Test
    public void testImportItem() throws IOException {
        //     页号
        int pageNo = 1;
        //     页大小
        int pageSize = 1000;
        while (true) {
            System.out.println("正在导入第"+pageNo+"页数据");
            // 1. 根据页号、页大小；每次查询10000条数据。
            Page<Item> page = itemService.lambdaQuery().eq(Item::getStatus, 1).page(new Page<>(pageNo, pageSize));
            List<Item> itemList = page.getRecords();
            if (CollUtils.isEmpty(itemList)) {
                break;
            }
            // 2. 将每条数据转换为`ItemDoc`，并设置到`IndexRequest`
            List<ItemDoc> itemDocList = BeanUtils.copyList(itemList, ItemDoc.class);
            // 3. 将上述的`1000`个`IndexRequest`对象加入到`BulkRequest`中
            BulkRequest bulkRequest = new BulkRequest();
            for (ItemDoc itemDoc : itemDocList) {
                IndexRequest indexRequest = new IndexRequest(INDEX_NAME).id(itemDoc.getId().toString());
                indexRequest.source(JSONUtil.toJsonStr(itemDoc), XContentType.JSON);
                bulkRequest.add(indexRequest);
            }
            // 4. 提交`BulkRequest`
            client.bulk(bulkRequest, RequestOptions.DEFAULT);
            System.out.println("第"+pageNo+"页数据导入完成");
            System.out.println("-------------------------");
            // 5. 继续分页查询，直到没有数据为止
            pageNo++;
        }
    }
}
