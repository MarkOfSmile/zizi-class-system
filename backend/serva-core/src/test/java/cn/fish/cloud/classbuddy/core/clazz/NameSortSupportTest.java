package cn.fish.cloud.classbuddy.core.clazz;

import cn.fish.cloud.classbuddy.core.clazz.support.NameSortSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 姓名排序键测试：中文拼音、英文小写、去空格与混合姓名。
 */
class NameSortSupportTest {

    @Test
    void shouldConvertChineseNameToPinyin() {
        assertTrue(NameSortSupport.sortKey("小明").startsWith("xiaoming"));
        assertTrue(NameSortSupport.sortKey("张三").startsWith("zhangsan"));
    }

    @Test
    void shouldLowercaseEnglishAndRemoveSpaces() {
        assertEquals("amy", NameSortSupport.sortKey(" Amy "));
        assertEquals("zhangsan", NameSortSupport.sortKey("张 三"));
        assertEquals("amywang", NameSortSupport.sortKey("Amy 王"));
    }

    @Test
    void shouldHandleEmptyName() {
        assertEquals("", NameSortSupport.sortKey(null));
        assertEquals("", NameSortSupport.sortKey("   "));
    }
}
