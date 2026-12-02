package com.shuyu.books.service;

import com.shuyu.books.common.PageResult;
import com.shuyu.books.dto.BookQueryDTO;
import com.shuyu.books.entity.Book;
import com.shuyu.books.vo.DynastyStatVO;

import java.util.List;

/**
 * 经典图书业务层接口（Service 接口层）。
 */
public interface BookService {

    /**
     * 统计当前在架图书总数。
     *
     * @return long 状态为上架（status=1）的图书总条数
     */
    long countActiveBooks();

    /**
     * 分页多条件检索并排序经典图书。
     *
     * @param query 检索条件参数对象（包含关键词、书名、作者、朝代、首字母、排序方式和分页参数）
     * @return PageResult<Book> 分页包装后的图书列表及总条数
     */
    PageResult<Book> searchBooks(BookQueryDTO query);

    /**
     * 根据图书主键 ID 查询单本上架图书详情。
     *
     * @param id 图书主键 ID
     * @return Book 完整的图书元数据对象（若不存在或已下架则抛出 404 异常）
     */
    Book getBookById(Long id);

    /**
     * 查询已入库图书的朝代分布统计。
     *
     * @return List<DynastyStatVO> 各朝代名称及其对应的图书数量列表
     */
    List<DynastyStatVO> listDynastyStats();

    /**
     * 查询多维图书排行榜（支持书架热度榜、总字数榜、章节数榜）。
     *
     * @param type    榜单类型：shelf（热度榜）/ words（字数榜）/ chapters（章节榜）
     * @param dynasty 可选朝代筛选（传 null 或空字符串表示不限朝代）
     * @param limit   返回前几条数据（默认 10，最多 50）
     * @return List<Book> 排好序的榜单图书列表
     */
    List<Book> listRankings(String type, String dynasty, Integer limit);
}
