package com.zzyl.nursing.service.impl;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zzyl.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.zzyl.nursing.mapper.ContractMapper;
import com.zzyl.nursing.domain.Contract;
import com.zzyl.nursing.service.IContractService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * 合同Service业务层处理
 * 
 * @author leocc001
 * @date 2026-03-17
 */
@Service
public class ContractServiceImpl extends ServiceImpl<ContractMapper, Contract> implements IContractService
{
    @Autowired
    private ContractMapper contractMapper;

    /**
     * 查询合同
     * 
     * @param id 合同主键
     * @return 合同
     */
    @Override
    public Contract selectContractById(Long id)
    {
        return getById(id);
    }

    /**
     * 查询合同列表
     * 
     * @param contract 合同
     * @return 合同
     */
    @Override
    public List<Contract> selectContractList(Contract contract)
    {
        return contractMapper.selectContractList(contract);
    }

    /**
     * 新增合同
     * 
     * @param contract 合同
     * @return 结果
     */
    @Override
    public int insertContract(Contract contract)
    {
        return save(contract) ? 1 : 0;
    }

    /**
     * 修改合同
     * 
     * @param contract 合同
     * @return 结果
     */
    @Override
    public int updateContract(Contract contract)
    {
        return updateById(contract) ? 1 : 0;
    }

    /**
     * 批量删除合同
     * 
     * @param ids 需要删除的合同主键
     * @return 结果
     */
    @Override
    public int deleteContractByIds(Long[] ids)
    {
        return removeByIds(Arrays.asList(ids)) ? 1 : 0;
    }

    /**
     * 删除合同信息
     * 
     * @param id 合同主键
     * @return 结果
     */
    @Override
    public int deleteContractById(Long id)
    {
        return removeById(id) ? 1 : 0;
    }

    /**
     * 更新合同状态
     */
    @Override
    public void updateContractStatus() {
//1.查询状态为0的合同--合同开始(2.1)时间小于等于当前时间(2.5)--合同结束时间2.1大于等于当前时间1.7
        List<Contract> list1 = list(Wrappers.<Contract>lambdaQuery()
                .eq(Contract::getStatus, 0)
                //合同开始时间小于等于当前时间
                .le(Contract::getStartDate, LocalDateTime.now())
                //合同结束时间大于等于当前时间
                .ge(Contract::getEndDate, LocalDateTime.now()));

        // 2.修改状态为1
        list1.forEach(item -> {
            item.setStatus(1);
        });

        // 3.批量更新
        updateBatchById(list1);

// 4.查询状态为1的合同--合同结束(2.5)时间小于等于当前时间(2.6)
        List<Contract> list2 = list(Wrappers.<Contract>lambdaQuery()
                .eq(Contract::getStatus, 1)
                //合同结束时间小于等于当前时间
                .le(Contract::getEndDate, LocalDateTime.now()));
        list2.forEach(item -> {
            item.setStatus(0);
        });
        // 5.批量更新
        updateBatchById(list2);
    }
}
