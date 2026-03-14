package com.hmall.search.service;

import com.hmall.search.domain.po.ItemDoc;
import com.hmall.search.domain.query.ItemPageQuery;
import com.hmall.search.domain.vo.PageVO;

import java.util.List;
import java.util.Map;

public interface ISearchService {
    void saveItemByid(Long id);

    void deleteItemById(Long id);

    PageVO<ItemDoc> search(ItemPageQuery query);

    Map<String, List<String>> filters(ItemPageQuery query);
}
