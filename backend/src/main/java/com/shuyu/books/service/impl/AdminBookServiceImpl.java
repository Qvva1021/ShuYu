package com.shuyu.books.service.impl;

import com.shuyu.books.common.BusinessException;
import com.shuyu.books.dto.AdminBookSaveDTO;
import com.shuyu.books.entity.Book;
import com.shuyu.books.mapper.BookMapper;
import com.shuyu.books.service.AdminBookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 管理员图书管理业务层实现类。
 */
@Service // 交给 Spring 容器管理
public class AdminBookServiceImpl implements AdminBookService {

    @Autowired
    private BookMapper bookMapper;

    @Override
    public Book createBook(AdminBookSaveDTO saveDTO) {
        Book book = new Book();
        // 1. 从前端提交的 DTO 中复制基础图书字段
        copyDtoToBook(saveDTO, book);

        // 2. 补齐数据库里必填且要求唯一的字段，防止插入报非空/唯一约束错误
        String uuid = UUID.randomUUID().toString().replace("-", "");
        book.setSourceUid("adm_" + uuid.substring(0, 8)); // 生成 12 位唯一编号
        book.setFingerprint(uuid); // 32 位唯一指纹

        // 3. 设置默认值（初始热度为 0，状态为 1 上架）
        book.setShelfCount(0);
        book.setStatus(1);
        LocalDateTime now = LocalDateTime.now();
        book.setCreatedAt(now);
        book.setUpdatedAt(now);

        // 4. 调用 MyBatis-Plus 的 insert 方法写入数据库
        bookMapper.insert(book);
        return book;
    }

    @Override
    public Book updateBook(Long id, AdminBookSaveDTO saveDTO) {
        // 1. 先查出原图书记录，确认它存在且处于上架状态
        Book book = bookMapper.selectById(id);
        if (book == null || (book.getStatus() != null && book.getStatus() == 0)) {
            throw new BusinessException(404, "未找到要修改的图书，或该图书已下架");
        }

        // 2. 用前端传来的新内容覆盖对应字段
        copyDtoToBook(saveDTO, book);
        book.setUpdatedAt(LocalDateTime.now());

        // 3. 调用 MyBatis-Plus 的 updateById 方法更新到数据库
        bookMapper.updateById(book);
        return book;
    }

    @Override
    public void offShelfBook(Long id) {
        // 1. 先确认图书是否存在
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new BusinessException(404, "未找到要下架的图书");
        }

        // 2. 把状态改为 0（下架），而不是真正从表里 DELETE，对用户书架记录影响最小
        book.setStatus(0);
        book.setUpdatedAt(LocalDateTime.now());
        bookMapper.updateById(book);
    }

    /**
     * 辅助方法：把前端表单传来的字段整理并填入 Book 实体中（新增和修改都会用到，避免写两遍）。
     */
    private void copyDtoToBook(AdminBookSaveDTO dto, Book book) {
        book.setTitle(dto.getTitle().trim());
        book.setAuthor(dto.getAuthor().trim());
        book.setDynasty(dto.getDynasty().trim());

        // 如果填了拼音首字母，取第一个字母并转成大写；没填则默认 "#"
        if (dto.getTitleInitial() != null && !dto.getTitleInitial().trim().isEmpty()) {
            book.setTitleInitial(dto.getTitleInitial().trim().substring(0, 1).toUpperCase());
        } else {
            book.setTitleInitial("#");
        }

        book.setTitlePinyin(dto.getTitlePinyin() == null ? "" : dto.getTitlePinyin().trim().toLowerCase());
        book.setLanguage(isBlank(dto.getLanguage()) ? "zh" : dto.getLanguage().trim());
        book.setCountry(isBlank(dto.getCountry()) ? "中国" : dto.getCountry().trim());
        book.setChapterUnit(isBlank(dto.getChapterUnit()) ? "章" : dto.getChapterUnit().trim());
        book.setChapterCount(dto.getChapterCount() == null || dto.getChapterCount() < 0 ? 0 : dto.getChapterCount());
        book.setWordCount(dto.getWordCount() == null || dto.getWordCount() < 0 ? 0L : dto.getWordCount());
        book.setSourceSite(isBlank(dto.getSourceSite()) ? "管理员录入" : dto.getSourceSite().trim());
        book.setSourceUrl(dto.getSourceUrl() == null ? "" : dto.getSourceUrl().trim());
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
