package com.bycd.platform.controller;

import com.bycd.platform.entity.SysDictItem;
import com.bycd.platform.entity.SysDictType;
import com.bycd.platform.service.SysDictAdminService;
import com.bycd.result.ResultData;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/platform/dict")
@RequiredArgsConstructor
public class SysDictController {

    private final SysDictAdminService sysDictAdminService;

    @GetMapping("/types")
    public ResultData<List<SysDictType>> listTypes(@RequestParam(required = false) String keyword) {
        return ResultData.ok(sysDictAdminService.listTypes(keyword));
    }

    @PostMapping("/types")
    public ResultData<Long> createType(@RequestBody SysDictType dto) {
        return ResultData.ok(sysDictAdminService.saveType(dto));
    }

    @PutMapping("/types/{id}")
    public ResultData<Long> updateType(@PathVariable Long id, @RequestBody SysDictType dto) {
        dto.setId(id);
        return ResultData.ok(sysDictAdminService.saveType(dto));
    }

    @DeleteMapping("/types/{id}")
    public ResultData<Void> deleteType(@PathVariable Long id) {
        sysDictAdminService.deleteType(id);
        return ResultData.ok();
    }

    @GetMapping("/items")
    public ResultData<List<SysDictItem>> listItems(@RequestParam(required = false) String dictType) {
        return ResultData.ok(sysDictAdminService.listItems(dictType));
    }

    @PostMapping("/items")
    public ResultData<Long> createItem(@RequestBody SysDictItem dto) {
        return ResultData.ok(sysDictAdminService.saveItem(dto));
    }

    @PutMapping("/items/{id}")
    public ResultData<Long> updateItem(@PathVariable Long id, @RequestBody SysDictItem dto) {
        dto.setId(id);
        return ResultData.ok(sysDictAdminService.saveItem(dto));
    }

    @DeleteMapping("/items/{id}")
    public ResultData<Void> deleteItem(@PathVariable Long id) {
        sysDictAdminService.deleteItem(id);
        return ResultData.ok();
    }
}
