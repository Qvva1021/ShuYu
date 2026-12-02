package com.shuyu.books.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.shuyu.books.common.BusinessException;
import com.shuyu.books.common.PageResult;
import com.shuyu.books.dto.BookQueryDTO;
import com.shuyu.books.entity.Book;
import com.shuyu.books.mapper.BookMapper;
import com.shuyu.books.service.BookService;
import com.shuyu.books.vo.DynastyStatVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * 经典图书业务层实现类。
 */
@Service // 交给 Spring 容器管理
public class BookServiceImpl implements BookService {

    /**
     * 允许前端传入的排序字段白名单，防止拼接非法排序字段
     */
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("initial", "words", "chapters", "shelf");

    @Autowired // 自动注入 BookMapper
    private BookMapper bookMapper;

    @Override
    public long countActiveBooks() {
        return bookMapper.countActiveBooks();
    }

    @Override
    public PageResult<Book> searchBooks(BookQueryDTO query) {
        BookQueryDTO safeQuery = (query == null) ? new BookQueryDTO() : query;
        int page = Math.max(1, safeQuery.getPage());
        int size = safeQuery.clampSize();
        int offset = (page - 1) * size;
        String sortKey = buildSortKey(safeQuery.getSortBy(), safeQuery.getOrder());

        long total = bookMapper.countByQuery(safeQuery);
        List<Book> records = (total == 0)
                ? List.of()
                : bookMapper.selectByQuery(safeQuery, sortKey, offset, size);
        return new PageResult<>(records, total, page, size);
    }

    @Override
    public Book getBookById(Long id) {
        Book book = bookMapper.selectActiveById(id);
        if (book == null) {
            throw new BusinessException(404, "未找到对应的经典图书记录");
        }
        return book;
    }

    @Override
    public List<DynastyStatVO> listDynastyStats() {
        return bookMapper.selectDynastyStats();
    }

    @Override
    public List<Book> listRankings(String type, String dynasty, Integer limit) {
        // 1. 限制返回条数在 1~50 之间，如果不传默认返回前 10 名
        int safeLimit = (limit == null) ? 10 : Math.min(50, Math.max(1, limit));

        // 2. 用 MyBatis-Plus 的 QueryWrapper 构造查询条件，不用自己写 SQL
        QueryWrapper<Book> wrapper = new QueryWrapper<>();
        // 只查询状态为“上架（status = 1）”的图书
        wrapper.eq("status", 1);

        // 如果前端选了某个朝代（例如“清”、“唐”），就加上朝代条件
        if (dynasty != null && !dynasty.trim().isEmpty()) {
            wrapper.eq("dynasty", dynasty.trim());
        }

        // 3. 根据榜单类型决定按哪个字段从高到低排序
        String rankType = (type == null) ? "shelf" : type.trim().toLowerCase();
        if ("words".equals(rankType)) {
            // 浩瀚字数榜：按 word_count 降序
            wrapper.orderByDesc("word_count");
        } else if ("chapters".equals(rankType)) {
            // 长卷章节榜：按 chapter_count 降序
            wrapper.orderByDesc("chapter_count");
        } else {
            // 默认是书架热度榜：先按加入书架人数降序，人数相同时按字数降序
            wrapper.orderByDesc("shelf_count").orderByDesc("word_count");
        }

        // 4. 加上 id 升序保证同分顺序稳定，并截取前 safeLimit 条
        wrapper.orderByAsc("id").last("LIMIT " + safeLimit);
        return bookMapper.selectList(wrapper);
    }

    private String buildSortKey(String sortBy, String order) {
        String field = (sortBy == null) ? "shelf" : sortBy.trim().toLowerCase();
        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            field = "shelf";
        }
        String dir = "asc".equalsIgnoreCase(order) ? "asc" : "desc";
        // 按拼音首字母排序时默认 A-Z 升序
        if ("initial".equals(field) && order == null) {
            dir = "asc";
        }
        return field + "_" + dir;
    }
}
