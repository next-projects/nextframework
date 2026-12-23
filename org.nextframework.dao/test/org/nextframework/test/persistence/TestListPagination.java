package org.nextframework.test.persistence;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.nextframework.controller.crud.ListViewFilter;
import org.nextframework.persistence.ResultListImpl;

public class TestListPagination {

	@Test
	public void defaultPageSizeIsThirty() {
		ListViewFilter filter = new ListViewFilter();
		assertEquals(ListViewFilter.DEFAULT_PAGE_SIZE, filter.getPageSize());
	}

	@Test
	public void programmaticPageSizeMayExceedRequestLimit() {
		ListViewFilter filter = new ListViewFilter();
		filter.setPageSize(Integer.MAX_VALUE);
		assertEquals(Integer.MAX_VALUE, filter.getPageSize());
	}

	@Test(expected = IllegalArgumentException.class)
	public void resultListRejectsZeroPageSizeBeforeQuery() {
		ListViewFilter filter = new ListViewFilter();
		filter.setPageSize(0);
		new ResultListImpl<>(null, filter);
	}
}
