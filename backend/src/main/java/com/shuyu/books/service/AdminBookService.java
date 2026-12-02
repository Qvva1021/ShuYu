package com.shuyu.books.service;

import com.shuyu.books.dto.AdminBookSaveDTO;
import com.shuyu.books.entity.Book;

/**
 * 管理员图书管理业务层接口（Service 接口层）。
 */
public interface AdminBookService {

    /**
     * 管理员新增一本经典图书（后端会自动生成唯一编号与去重指纹）。
     *
     * @param saveDTO 新增图书请求对象（包含书名、作者、朝代、章节数、字数等信息）
     * @return Book 保存到数据库后的完整图书对象（包含自动生成的主键 ID）
     */
    Book createBook(AdminBookSaveDTO saveDTO);

    /**
     * 管理员修改指定图书的信息。
     *
     * @param id      要修改的图书主键 ID
     * @param saveDTO 修改后的图书表单参数对象
     * @return Book 更新后的最新图书对象
     */
    Book updateBook(Long id, AdminBookSaveDTO saveDTO);

    /**
     * 管理员下架图书（将图书 status 改为 0，而不是直接物理删除，对关联书架数据影响最小）。
     *
     * @param id 要下架的图书主键 ID
     */
    void offShelfBook(Long id);
}
