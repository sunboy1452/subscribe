package com.yueguanji.backend.menus;

import com.yueguanji.backend.systemconfig.MenuSaleMode;
import java.util.List;

public record MenuScheduleListResponse(MenuSaleMode mode, List<MenuScheduleDayResponse> days) {}
