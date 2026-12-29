package com.bycd.platform.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.exception.BusinessException;
import com.bycd.platform.entity.SysDictItem;
import com.bycd.platform.entity.SysDictType;
import com.bycd.platform.mapper.SysDictItemMapper;
import com.bycd.platform.mapper.SysDictTypeMapper;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SysDictAdminService {

    private final SysDictTypeMapper sysDictTypeMapper;
    private final SysDictItemMapper sysDictItemMapper;

    public List<SysDictType> listTypes(String keyword) {
        return sysDictTypeMapper.selectList(Wrappers.<SysDictType>lambdaQuery()
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(SysDictType::getDictType, keyword)
                        .or()
                        .like(SysDictType::getDictName, keyword))
                .orderByAsc(SysDictType::getId));
    }

    public Long saveType(SysDictType dto) {
        if (dto == null || !StringUtils.hasText(dto.getDictType())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "字典类型编码不能为空");
        }
        if (!StringUtils.hasText(dto.getDictName())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "字典类型名称不能为空");
        }
        String type = dto.getDictType().trim();
        String name = dto.getDictName().trim();
        SysDictType duplicate = sysDictTypeMapper.selectOne(Wrappers.<SysDictType>lambdaQuery()
                .eq(SysDictType::getDictType, type)
                .ne(dto.getId() != null, SysDictType::getId, dto.getId())
                .last("LIMIT 1"));
        if (duplicate != null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "字典类型编码已存在");
        }
        int status = dto.getStatus() == null ? 1 : dto.getStatus();
        if (dto.getId() == null) {
            SysDictType entity = new SysDictType();
            entity.setDictType(type);
            entity.setDictName(name);
            entity.setRemark(dto.getRemark());
            entity.setStatus(status);
            sysDictTypeMapper.insert(entity);
            return entity.getId();
        }
        SysDictType existing = sysDictTypeMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "字典类型不存在");
        }
        existing.setDictType(type);
        existing.setDictName(name);
        existing.setRemark(dto.getRemark());
        existing.setStatus(status);
        sysDictTypeMapper.updateById(existing);
        return existing.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteType(Long id) {
        SysDictType existing = sysDictTypeMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "字典类型不存在");
        }
        sysDictItemMapper.delete(Wrappers.<SysDictItem>lambdaQuery()
                .eq(SysDictItem::getDictType, existing.getDictType()));
        sysDictTypeMapper.deleteById(id);
    }

    public List<SysDictItem> listItems(String dictType) {
        return sysDictItemMapper.selectList(Wrappers.<SysDictItem>lambdaQuery()
                .eq(StringUtils.hasText(dictType), SysDictItem::getDictType, dictType)
                .orderByAsc(SysDictItem::getSortNo)
                .orderByAsc(SysDictItem::getId));
    }

    public Long saveItem(SysDictItem dto) {
        if (dto == null || !StringUtils.hasText(dto.getDictType())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "字典类型不能为空");
        }
        if (!StringUtils.hasText(dto.getItemValue())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "字典值不能为空");
        }
        if (!StringUtils.hasText(dto.getItemLabel())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "字典显示文本不能为空");
        }
        String type = dto.getDictType().trim();
        String value = dto.getItemValue().trim();
        String label = dto.getItemLabel().trim();
        SysDictType typeEntity = sysDictTypeMapper.selectOne(Wrappers.<SysDictType>lambdaQuery()
                .eq(SysDictType::getDictType, type)
                .last("LIMIT 1"));
        if (typeEntity == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "所属字典类型不存在");
        }
        SysDictItem duplicate = sysDictItemMapper.selectOne(Wrappers.<SysDictItem>lambdaQuery()
                .eq(SysDictItem::getDictType, type)
                .eq(SysDictItem::getItemValue, value)
                .ne(dto.getId() != null, SysDictItem::getId, dto.getId())
                .last("LIMIT 1"));
        if (duplicate != null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "同一字典类型下字典值不能重复");
        }
        int sortNo = dto.getSortNo() == null ? 0 : dto.getSortNo();
        int status = dto.getStatus() == null ? 1 : dto.getStatus();
        if (dto.getId() == null) {
            SysDictItem entity = new SysDictItem();
            entity.setDictType(type);
            entity.setItemValue(value);
            entity.setItemLabel(label);
            entity.setSortNo(sortNo);
            entity.setStatus(status);
            sysDictItemMapper.insert(entity);
            return entity.getId();
        }
        SysDictItem existing = sysDictItemMapper.selectById(dto.getId());
        if (existing == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "字典项不存在");
        }
        existing.setDictType(type);
        existing.setItemValue(value);
        existing.setItemLabel(label);
        existing.setSortNo(sortNo);
        existing.setStatus(status);
        sysDictItemMapper.updateById(existing);
        return existing.getId();
    }

    public void deleteItem(Long id) {
        if (sysDictItemMapper.selectById(id) == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "字典项不存在");
        }
        sysDictItemMapper.deleteById(id);
    }
}
