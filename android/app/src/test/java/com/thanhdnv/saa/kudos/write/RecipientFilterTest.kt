package com.thanhdnv.saa.kudos.write

import org.junit.Assert.assertEquals
import org.junit.Test

/** ALG-006 (FR-312): case-, diacritic- and đ-insensitive contains; order kept; empty query keeps everyone. */
class RecipientFilterTest {
    private val nhat = RecipientOption("1", "Dương Huỳnh Xuân Nhật", "CEVC1")
    private val duc = RecipientOption("2", "Nguyễn Văn Đức", "CEVC2")
    private val anh = RecipientOption("3", "Trần Ánh Dương", "CEVC1")
    private val all = listOf(nhat, duc, anh)

    private fun ids(query: String) = filterRecipients(all, query).map { it.id }

    @Test
    fun `an empty or blank query keeps everyone in order`() {
        assertEquals(listOf("1", "2", "3"), ids(""))
        assertEquals(listOf("1", "2", "3"), ids("   "))
    }

    @Test
    fun `plain letters match accented names`() {
        assertEquals(listOf("1"), ids("nhat"))
    }

    @Test
    fun `upper case and accents in the query match`() {
        assertEquals(listOf("1"), ids("XUÂN"))
        assertEquals(listOf("1"), ids("xuan"))
    }

    @Test
    fun `d with a stroke folds to d in both directions (decision 2026-12-14)`() {
        assertEquals(listOf("2"), ids("duc"))
        assertEquals(listOf("2"), ids("ĐỨC"))
        assertEquals(listOf("2"), ids("đuc"))
        assertEquals(listOf("1", "3"), ids("duong"))
    }

    @Test
    fun `the query matches inside the name and is trimmed`() {
        assertEquals(listOf("2"), ids("  van d "))
    }

    @Test
    fun `no match gives an empty list`() {
        assertEquals(emptyList<String>(), ids("zzz"))
    }
}
