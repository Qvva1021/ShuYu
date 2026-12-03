package com.shuyu.books;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.shuyu.books.common.BusinessException;
import com.shuyu.books.common.PageResult;
import com.shuyu.books.dto.AdminBookSaveDTO;
import com.shuyu.books.dto.BookQueryDTO;
import com.shuyu.books.dto.BookshelfAddDTO;
import com.shuyu.books.dto.BookshelfUpdateDTO;
import com.shuyu.books.dto.LoginDTO;
import com.shuyu.books.dto.RegisterDTO;
import com.shuyu.books.entity.Book;
import com.shuyu.books.entity.SysUser;
import com.shuyu.books.entity.UserBookshelf;
import com.shuyu.books.mapper.BookMapper;
import com.shuyu.books.mapper.SysUserMapper;
import com.shuyu.books.mapper.UserBookshelfMapper;
import com.shuyu.books.service.impl.AdminBookServiceImpl;
import com.shuyu.books.service.impl.AuthServiceImpl;
import com.shuyu.books.service.impl.BookServiceImpl;
import com.shuyu.books.service.impl.BookshelfServiceImpl;
import com.shuyu.books.vo.BookshelfVO;
import com.shuyu.books.vo.UserVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Service 层单元测试（使用 Mockito 的 @Mock + @InjectMocks）。
 * 特点：不启动 Spring 容器、不连接真实 MySQL，只专注验证核心业务逻辑与边界异常处理。
 */
@ExtendWith(MockitoExtension.class)
class ShuyuServiceTests {

    // ==================== 造出下层 Mapper 的“假替身”（@Mock） ====================

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private BookMapper bookMapper;

    @Mock
    private UserBookshelfMapper bookshelfMapper;

    // ==================== 把假替身自动注入到真正要测的 Service（@InjectMocks） ====================

    @InjectMocks
    private AuthServiceImpl authService;

    @InjectMocks
    private BookshelfServiceImpl bookshelfService;

    @InjectMocks
    private AdminBookServiceImpl adminBookService;

    @InjectMocks
    private BookServiceImpl bookService;

    /**
     * 测试 1：用户注册 —— 正常注册默认赋予 USER 角色，用户名重复时拒绝插入并抛出 400 异常。
     */
    @Test
    void registerSuccessAndDuplicateThrowsException() {
        // 场景 A：用户名未被占用，注册成功
        RegisterDTO okDto = new RegisterDTO();
        okDto.setUsername("  liqingzhao  ");
        okDto.setPassword("123456");
        okDto.setNickname(""); // 留空则应默认回填用户名

        when(sysUserMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
        // 模拟数据库回填自增 ID
        when(sysUserMapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
            SysUser saved = invocation.getArgument(0);
            saved.setId(101L);
            return 1;
        });

        UserVO userVO = authService.register(okDto);
        assertEquals(101L, userVO.getId());
        assertEquals("liqingzhao", userVO.getUsername());
        assertEquals("liqingzhao", userVO.getNickname());
        assertEquals("USER", userVO.getRole());

        // 场景 B：用户名已存在，应抛出 400 BusinessException，且不能再调 insert
        SysUser existing = new SysUser();
        existing.setId(2L);
        existing.setUsername("liqingzhao");
        when(sysUserMapper.selectOne(any(QueryWrapper.class))).thenReturn(existing);

        BusinessException ex = assertThrows(BusinessException.class, () -> authService.register(okDto));
        assertEquals(400, ex.getCode());
        // 加上场景 A 的 1 次，总共只应调用过 1 次 insert
        verify(sysUserMapper, times(1)).insert(any(SysUser.class));
    }

    /**
     * 测试 2：用户登录 —— 账号禁用、密码错误、身份入口不匹配时分别准确拦截至对应状态码。
     */
    @Test
    void loginRoleMismatchAndDisabledUserThrowsForbidden() {
        SysUser adminUser = new SysUser();
        adminUser.setId(1L);
        adminUser.setUsername("admin");
        adminUser.setPasswordHash("123456");
        adminUser.setNickname("管理员");
        adminUser.setRole("ADMIN");
        adminUser.setStatus(1);

        when(sysUserMapper.selectOne(any(QueryWrapper.class))).thenReturn(adminUser);

        // 场景 A：管理员账号误选“普通读者（USER）”入口登录 -> 403
        LoginDTO wrongRoleDto = new LoginDTO();
        wrongRoleDto.setUsername("admin");
        wrongRoleDto.setPassword("123456");
        wrongRoleDto.setLoginRole("USER");

        BusinessException roleEx = assertThrows(BusinessException.class, () -> authService.login(wrongRoleDto));
        assertEquals(403, roleEx.getCode());

        // 场景 B：密码错误 -> 400
        LoginDTO wrongPwdDto = new LoginDTO();
        wrongPwdDto.setUsername("admin");
        wrongPwdDto.setPassword("wrong");
        wrongPwdDto.setLoginRole("ADMIN");

        BusinessException pwdEx = assertThrows(BusinessException.class, () -> authService.login(wrongPwdDto));
        assertEquals(400, pwdEx.getCode());

        // 场景 C：账号被禁用（status = 0） -> 403
        adminUser.setStatus(0);
        LoginDTO disabledDto = new LoginDTO();
        disabledDto.setUsername("admin");
        disabledDto.setPassword("123456");
        disabledDto.setLoginRole("ADMIN");

        BusinessException disabledEx = assertThrows(BusinessException.class, () -> authService.login(disabledDto));
        assertEquals(403, disabledEx.getCode());
    }

    /**
     * 测试 3：加入书架 —— 首次加入默认 WANT 且图书热度 +1；重复加入幂等返回；已下架图书报错 404。
     */
    @Test
    void addToBookshelfNewIdempotentAndOffShelfBook() {
        SysUser reader = new SysUser();
        reader.setId(2L);
        reader.setUsername("reader");

        Book hongloumeng = new Book();
        hongloumeng.setId(135L);
        hongloumeng.setTitle("红楼梦");
        hongloumeng.setAuthor("曹雪芹");
        hongloumeng.setDynasty("清");
        hongloumeng.setChapterCount(120);
        hongloumeng.setShelfCount(328);
        hongloumeng.setStatus(1);

        BookshelfAddDTO addDTO = new BookshelfAddDTO();
        addDTO.setUserId(2L);
        addDTO.setBookId(135L);

        when(sysUserMapper.selectById(2L)).thenReturn(reader);
        when(bookMapper.selectActiveById(135L)).thenReturn(hongloumeng);

        // 场景 A：第一次加入书架（书架表查不到记录）
        when(bookshelfMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
        BookshelfVO firstResult = bookshelfService.addToBookshelf(addDTO);

        assertEquals("WANT", firstResult.getReadStatus());
        assertEquals(0, firstResult.getCurrentChapter());
        assertEquals(0, BigDecimal.ZERO.compareTo(firstResult.getProgressPercent()));
        assertEquals(329, hongloumeng.getShelfCount());
        verify(bookshelfMapper, times(1)).insert(any(UserBookshelf.class));
        verify(bookMapper, times(1)).updateById(hongloumeng);

        // 场景 B：重复点击加入书架 -> 幂等返回原记录，不再加 shelfCount，也不重复 insert
        UserBookshelf existShelf = new UserBookshelf();
        existShelf.setId(88L);
        existShelf.setUserId(2L);
        existShelf.setBookId(135L);
        existShelf.setReadStatus("READING");
        existShelf.setCurrentChapter(20);
        existShelf.setProgressPercent(new BigDecimal("16.67"));
        when(bookshelfMapper.selectOne(any(QueryWrapper.class))).thenReturn(existShelf);

        BookshelfVO secondResult = bookshelfService.addToBookshelf(addDTO);
        assertEquals("READING", secondResult.getReadStatus());
        assertEquals(329, hongloumeng.getShelfCount());
        verify(bookshelfMapper, times(1)).insert(any(UserBookshelf.class));

        // 场景 C：已下架或不存在的图书（selectActiveById 返回 null） -> 404
        when(bookMapper.selectActiveById(999999L)).thenReturn(null);
        BookshelfAddDTO missingDto = new BookshelfAddDTO();
        missingDto.setUserId(2L);
        missingDto.setBookId(999999L);

        BusinessException notFoundEx = assertThrows(BusinessException.class, () -> bookshelfService.addToBookshelf(missingDto));
        assertEquals(404, notFoundEx.getCode());
    }

    /**
     * 测试 4：更新阅读进度 —— 验证百分比计算、章节封顶、总章数为 0 防除零、切换状态保留进度以及“已读”自动 100%。
     */
    @Test
    void updateProgressCalculatesPercentAndHandlesBoundaries() {
        Book book = new Book();
        book.setId(135L);
        book.setTitle("红楼梦");
        book.setChapterCount(120);

        UserBookshelf shelf = new UserBookshelf();
        shelf.setId(1L);
        shelf.setUserId(2L);
        shelf.setBookId(135L);
        shelf.setReadStatus("READING");
        shelf.setCurrentChapter(20);
        shelf.setProgressPercent(new BigDecimal("16.67"));

        when(bookshelfMapper.selectOne(any(QueryWrapper.class))).thenReturn(shelf);
        when(bookMapper.selectById(135L)).thenReturn(book);

        // 场景 A：正常更新章节 20/120 -> 16.67%
        BookshelfUpdateDTO readingDto = new BookshelfUpdateDTO();
        readingDto.setUserId(2L);
        readingDto.setReadStatus("READING");
        readingDto.setCurrentChapter(20);
        BookshelfVO readingVo = bookshelfService.updateProgress(135L, readingDto);
        assertEquals(0, new BigDecimal("16.67").compareTo(readingVo.getProgressPercent()));

        // 场景 B：在读切到想读且不传 currentChapter -> 保留原 20 回与 16.67% 进度，方便再读回来
        BookshelfUpdateDTO wantDto = new BookshelfUpdateDTO();
        wantDto.setUserId(2L);
        wantDto.setReadStatus("WANT");
        BookshelfVO wantVo = bookshelfService.updateProgress(135L, wantDto);
        assertEquals("WANT", wantVo.getReadStatus());
        assertEquals(20, wantVo.getCurrentChapter());
        assertEquals(0, new BigDecimal("16.67").compareTo(wantVo.getProgressPercent()));

        // 场景 C：输入章节超过总章数（如 999 > 120）自动封顶；状态改为 FINISHED 自动 100.00%
        BookshelfUpdateDTO overDto = new BookshelfUpdateDTO();
        overDto.setUserId(2L);
        overDto.setReadStatus("READING");
        overDto.setCurrentChapter(999);
        BookshelfVO overVo = bookshelfService.updateProgress(135L, overDto);
        assertEquals(120, overVo.getCurrentChapter());

        BookshelfUpdateDTO finishedDto = new BookshelfUpdateDTO();
        finishedDto.setUserId(2L);
        finishedDto.setReadStatus("FINISHED");
        finishedDto.setCurrentChapter(50);
        BookshelfVO finishedVo = bookshelfService.updateProgress(135L, finishedDto);
        assertEquals(120, finishedVo.getCurrentChapter());
        assertEquals(0, new BigDecimal("100.00").compareTo(finishedVo.getProgressPercent()));

        // 场景 D：总章节数为 0 时安全返回 0%，不能抛出 ArithmeticException
        book.setChapterCount(0);
        BookshelfUpdateDTO zeroChapterDto = new BookshelfUpdateDTO();
        zeroChapterDto.setUserId(2L);
        zeroChapterDto.setReadStatus("READING");
        zeroChapterDto.setCurrentChapter(5);
        BookshelfVO zeroVo = bookshelfService.updateProgress(135L, zeroChapterDto);
        assertEquals(0, BigDecimal.ZERO.compareTo(zeroVo.getProgressPercent()));
    }

    /**
     * 测试 5：管理员新增与逻辑下架图书 —— 自动生成编号/指纹、默认值规范化，下架改 status=0 而非物理删除。
     */
    @Test
    void adminCreateAndOffShelfBookSetsDefaultsAndLogicalDelete() {
        AdminBookSaveDTO saveDTO = new AdminBookSaveDTO();
        saveDTO.setTitle("  世说新语  ");
        saveDTO.setTitleInitial("s");
        saveDTO.setAuthor(" 刘义庆 ");
        saveDTO.setDynasty(" 南北朝 ");
        saveDTO.setChapterCount(36);
        saveDTO.setWordCount(62000L);

        when(bookMapper.insert(any(Book.class))).thenAnswer(invocation -> {
            Book b = invocation.getArgument(0);
            b.setId(5001L);
            return 1;
        });

        Book created = adminBookService.createBook(saveDTO);
        assertEquals(5001L, created.getId());
        assertEquals("世说新语", created.getTitle());
        assertEquals("S", created.getTitleInitial());
        assertEquals(1, created.getStatus());
        assertEquals(0, created.getShelfCount());
        assertNotNull(created.getSourceUid());
        assertTrue(created.getSourceUid().startsWith("adm_"));
        assertNotNull(created.getFingerprint());
        assertEquals(32, created.getFingerprint().length());

        // 逻辑下架：把 status 改为 0 后调用 updateById，绝不能调用物理删除 deleteById
        when(bookMapper.selectById(5001L)).thenReturn(created);
        adminBookService.offShelfBook(5001L);
        assertEquals(0, created.getStatus());
        verify(bookMapper, times(1)).updateById(created);
        verify(bookMapper, never()).deleteById(any(Book.class));
        verify(bookMapper, never()).deleteById(any(Long.class));

        // 下架不存在的图书 -> 404
        when(bookMapper.selectById(888888L)).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class, () -> adminBookService.offShelfBook(888888L));
        assertEquals(404, ex.getCode());
    }

    /**
     * 测试 6：图书目录与检索短路 —— 当总数为 0 时不再查明细列表，排行榜正常走 QueryWrapper 查询。
     */
    @Test
    void searchBooksSkipsSelectWhenEmptyAndListRankingsWorks() {
        BookQueryDTO emptyQuery = new BookQueryDTO();
        emptyQuery.setKeyword("不存在的古籍书名");
        emptyQuery.setPage(1);
        emptyQuery.setSize(12);

        when(bookMapper.countByQuery(any(BookQueryDTO.class))).thenReturn(0L);
        PageResult<Book> emptyPage = bookService.searchBooks(emptyQuery);
        assertEquals(0L, emptyPage.getTotal());
        assertTrue(emptyPage.getRecords().isEmpty());
        verify(bookMapper, never()).selectByQuery(any(), anyString(), anyInt(), anyInt());

        Book topBook = new Book();
        topBook.setId(135L);
        topBook.setTitle("红楼梦");
        when(bookMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(topBook));

        List<Book> rankings = bookService.listRankings("shelf", "清", 999);
        assertEquals(1, rankings.size());
        assertEquals("红楼梦", rankings.get(0).getTitle());
    }
}
