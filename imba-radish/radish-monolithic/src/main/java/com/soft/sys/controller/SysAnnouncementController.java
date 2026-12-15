package com.soft.sys.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @auther cyx
 *  
 * @date 2025/5/3 0:25
 **/

@RequestMapping(value = "/announcement")
@RestController
@Tag(name = "公告")
public class SysAnnouncementController {
}
