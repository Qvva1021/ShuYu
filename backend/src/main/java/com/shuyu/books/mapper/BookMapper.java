package com.shuyu.books.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shuyu.books.dto.BookQueryDTO;
import com.shuyu.books.entity.Book;
import com.shuyu.books.vo.DynastyStatVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 图书表持久层接口（Mapper 层）。
 * 继承 MyBatis-Plus 的 BaseMapper<Book> 后，自动拥有了单表的 insert、updateById、selectById、selectList 等方法，
 * 不需要再手写基础的增删改查 SQL 语句。
 */
public interface BookMapper extends BaseMapper<Book> {

    /**
     * 统计所有上架图书总数（对应 BookMapper.xml）。
     */
    long countActiveBooks();

    /**
     * 按条件统计符合检索条件的图书数量（对应 BookMapper.xml）。
     */
    long countByQuery(@Param("q") BookQueryDTO query);

    /**
     * 按条件分页与排序检索图书列表（对应 BookMapper.xml）。
     */
    List<Book> selectByQuery(
            @Param("q") BookQueryDTO query,
            @Param("sortKey") String sortKey,
            @Param("offset") int offset,
            @Param("limit") int limit
    );

    /**
     * 按主键查询上架（status = 1）图书详情（对应 BookMapper.xml）。
     */
    Book selectActiveById(@Param("id") Long id);

    /**
     * 统计各朝代上架图书数量（按数量降序，对应 BookMapper.xml）。
     */
    List<DynastyStatVO> selectDynastyStats();
}
