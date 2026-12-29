package com.bycd.file.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.bycd.exception.BusinessException;
import com.bycd.result.ResultData;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.support.FileStorage;
import com.bycd.vo.UploadResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/17 15:53
 * @Description: 文件接口：上传、删除、私有对象签名
 *
 * 调用方式统一为：前端先调上传拿到 url，再把 url 交给对应业务接口保存。
 * 例如头像就是上传后调 auth 服务的 PUT /auth/avatar。
 */
@Tag(name = "文件", description = "图片和 PDF 的上传、删除、私有对象签名")
@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
public class FileController {

    /**
     * 业务类型白名单，防止通过参数拼出任意目录。
     * 新增业务场景时在这里加一项即可。
     */
    private static final Set<String> BIZ = Set.of("avatar", "review", "license", "report", "common");

    /** 可见性取值，public 走匿名直链，private 走临时签名 */
    private static final String PUBLIC = "public";
    private static final String PRIVATE = "private";

    private final FileStorage fileStorage;

    /**
     * 上传文件。
     * 图片类场景传 visibility=public，报告类隐私文件传 visibility=private。
     */
    @Operation(summary = "上传文件",
            description = "biz 取 avatar/review/license/report/common；visibility 取 public(默认)/private")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResultData<UploadResultVO> upload(@RequestPart("file") MultipartFile file,
                                             @RequestParam(defaultValue = "common") String biz,
                                             @RequestParam(defaultValue = PUBLIC) String visibility) {
        if (!BIZ.contains(biz)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "不支持的业务类型");
        }
        if (!PUBLIC.equals(visibility) && !PRIVATE.equals(visibility)) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "visibility 只能是 public 或 private");
        }
        Long accountId = StpUtil.getLoginIdAsLong();
        return ResultData.ok(fileStorage.upload(file, biz, accountId, visibility));
    }

    @Operation(summary = "删除文件", description = "只能删除自己上传的对象")
    @DeleteMapping
    public ResultData<Void> delete(@RequestParam String objectKey) {
        fileStorage.delete(objectKey, StpUtil.getLoginIdAsLong());
        return ResultData.ok();
    }

    @Operation(summary = "私有对象临时地址", description = "默认 15 分钟有效，可用于报告等隐私文件")
    @GetMapping("/presigned")
    public ResultData<String> presigned(@RequestParam String objectKey,
                                        @RequestParam(required = false) Integer expireSeconds) {
        return ResultData.ok(fileStorage.presignedGetUrl(objectKey, expireSeconds));
    }
}
