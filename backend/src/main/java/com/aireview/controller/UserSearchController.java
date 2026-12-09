package com.aireview.controller;

import com.aireview.common.Result;
import com.aireview.dto.UserBriefVO;
import com.aireview.service.UserSearchService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 用户搜索：按用户名/昵称/真实姓名匹配，用于发起一对一聊天。 */
@RestController
@RequestMapping("/api/users")
public class UserSearchController {
    private final UserSearchService userSearchService;

    public UserSearchController(UserSearchService userSearchService) {
        this.userSearchService = userSearchService;
    }

    @GetMapping("/search")
    public Result<List<UserBriefVO>> search(@RequestParam String keyword) {
        return Result.ok(userSearchService.search(keyword));
    }
}
