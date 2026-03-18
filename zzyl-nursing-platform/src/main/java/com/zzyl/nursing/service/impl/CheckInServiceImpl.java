package com.zzyl.nursing.service.impl;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import cn.hutool.core.util.IdcardUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zzyl.common.utils.CodeGenerator;
import com.zzyl.common.utils.DateUtils;
import com.zzyl.nursing.domain.*;
import com.zzyl.nursing.dto.CheckInApplyDto;
import com.zzyl.nursing.dto.CheckInElderDto;
import com.zzyl.nursing.mapper.*;
import com.zzyl.nursing.vo.CheckInConfigVo;
import com.zzyl.nursing.vo.CheckInDetailVo;
import com.zzyl.nursing.vo.CheckInElderVo;
import com.zzyl.nursing.vo.ElderFamilyVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.zzyl.nursing.service.ICheckInService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.transaction.annotation.Transactional;

/**
 * 入住Service业务层处理
 * 
 * @author leocc001
 * @date 2026-03-17
 */
@Service
public class CheckInServiceImpl extends ServiceImpl<CheckInMapper, CheckIn> implements ICheckInService
{
    @Autowired
    private CheckInMapper checkInMapper;

    @Autowired
    private ElderMapper elderMapper;

    @Autowired
    private BedMapper bedMapper;

    @Autowired
    private ContractMapper contractMapper;

    @Autowired
    private CheckInConfigMapper checkInConfigMapper;


    /**
     * 查询入住
     * 
     * @param id 入住主键
     * @return 入住
     */
    @Override
    public CheckIn selectCheckInById(Long id)
    {
        return getById(id);
    }

    /**
     * 查询入住列表
     * 
     * @param checkIn 入住
     * @return 入住
     */
    @Override
    public List<CheckIn> selectCheckInList(CheckIn checkIn)
    {
        return checkInMapper.selectCheckInList(checkIn);
    }

    /**
     * 新增入住
     * 
     * @param checkIn 入住
     * @return 结果
     */
    @Override
    public int insertCheckIn(CheckIn checkIn)
    {
        return save(checkIn) ? 1 : 0;
    }

    /**
     * 修改入住
     * 
     * @param checkIn 入住
     * @return 结果
     */
    @Override
    public int updateCheckIn(CheckIn checkIn)
    {
        return updateById(checkIn) ? 1 : 0;
    }

    /**
     * 批量删除入住
     * 
     * @param ids 需要删除的入住主键
     * @return 结果
     */
    @Override
    public int deleteCheckInByIds(Long[] ids)
    {
        return removeByIds(Arrays.asList(ids)) ? 1 : 0;
    }

    /**
     * 删除入住信息
     * 
     * @param id 入住主键
     * @return 结果
     */
    @Override
    public int deleteCheckInById(Long id)
    {
        return removeById(id) ? 1 : 0;
    }

    /**
     * 入住申请
     *
     * @param dto
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void apply(CheckInApplyDto dto) {
        //1. 判断老人是否入住
        //通过老人身份证、是否入住判断
        LambdaQueryWrapper<Elder> queryWrapper = new LambdaQueryWrapper<Elder>();
        queryWrapper.eq(Elder::getIdCardNo, dto.getCheckInElderDto().getIdCardNo())
                    .eq(Elder::getStatus, 1);
        Elder elder = elderMapper.selectOne(queryWrapper);
        if (ObjectUtil.isNotEmpty(elder)) {
            throw new RuntimeException("该老人已入住");
        }

        //2. 更新床位为最新状态--已入住
        Bed bed = bedMapper.selectById(dto.getCheckInConfigDto().getBedId());
        bed.setBedStatus(1);
        bedMapper.updateById(bed);

        //3. 新增或更新老人信息
        elder= insertOrUpdateElder(bed,dto.getCheckInElderDto());

        //4. 新增签约办理
        //生成合同编号
        String contractNo =  "HT" +CodeGenerator.generateContractNumber();
        insertContract(contractNo, elder,dto);

        //5. 新增入住信息
        CheckIn checkIn = insertCheckIn(elder,dto);

        //6. 新增入住配置
        insertCheckInConfig(checkIn.getId(), dto);

    }

    /**
     * 查询入住详情
     *
     * @param id
     * @return
     */
    @Override
    public CheckInDetailVo detail(Long id) {
        // 准备结果对象
        CheckInDetailVo vo = new CheckInDetailVo();
        //1. 设置入住配置响应数据
        CheckInConfigVo checkInConfigVo = new CheckInConfigVo();
        //1.2. 查询数据库中数据
        CheckIn checkIn = checkInMapper.selectById(id);
        //1.3. 设置结果对象
        BeanUtils.copyProperties(checkIn, checkInConfigVo);
        //1.4 拿取配置响应数据
        LambdaQueryWrapper<CheckInConfig> queryWrapper = new LambdaQueryWrapper<CheckInConfig>();
        queryWrapper.eq(CheckInConfig::getCheckInId, id);
        CheckInConfig checkInConfig = checkInConfigMapper.selectOne(queryWrapper);
        BeanUtils.copyProperties(checkInConfig, checkInConfigVo);
        vo.setCheckInConfigVo(checkInConfigVo);


        //2. 设置老人响应数据
        CheckInElderVo checkInElderVo = new CheckInElderVo();
        //2.1 获取老人ID
        Long elderId = checkIn.getElderId();
        Elder elder = elderMapper.selectById(elderId);
        BeanUtils.copyProperties(elder, checkInElderVo);
        //2.2从身份证中获取老人年龄
        checkInElderVo.setAge(IdcardUtil.getAgeByIdCard(elder.getIdCardNo()));
        vo.setCheckInElderVo(checkInElderVo);

        //3. 获取老人家属响应信息
        String remark = checkIn.getRemark();
        List<ElderFamilyVo> elderFamilyVos = JSON.parseArray(remark, ElderFamilyVo.class);
        vo.setElderFamilyVoList(elderFamilyVos);

        //4. 获取签约办理信息
        LambdaQueryWrapper<Contract> contractqueryWrapper = new LambdaQueryWrapper<Contract>();
        contractqueryWrapper.eq(Contract::getElderId, elderId);
        Contract contract = contractMapper.selectOne(contractqueryWrapper);
        vo.setContract(contract);

        return vo;
    }

    /**
     * 新增入住配置
     *
     * @param checkInId
     * @param dto
     */
    private void insertCheckInConfig(Long checkInId, CheckInApplyDto dto) {
        CheckInConfig checkInConfig = new CheckInConfig();
        BeanUtils.copyProperties(dto.getCheckInConfigDto(), checkInConfig);
        checkInConfig.setCheckInId(checkInId);
        checkInConfigMapper.insert(checkInConfig);
    }

    /**
     * 新增入住信息
     *
     * @param elder
     * @param dto
     */
    private CheckIn insertCheckIn(Elder elder, CheckInApplyDto dto) {
        CheckIn checkIn = new CheckIn();
        checkIn.setElderId(elder.getId());
        checkIn.setElderName(elder.getName());
        checkIn.setIdCardNo(elder.getIdCardNo());
        checkIn.setStartDate(dto.getCheckInConfigDto().getStartDate());
        checkIn.setEndDate(dto.getCheckInConfigDto().getEndDate());
        checkIn.setNursingLevelName(dto.getCheckInConfigDto().getNursingLevelName());
        checkIn.setBedNumber(elder.getBedNumber());
        checkIn.setRemark(JSON.toJSONString(dto.getElderFamilyDtoList()));
        checkIn.setStatus(0);
        checkInMapper.insert(checkIn);
        return checkIn;
    }

    /**
     * 新增签约办理
     *
     * @param contractNo
     * @param elder
     * @param dto
     */
    private void insertContract(String contractNo, Elder elder, CheckInApplyDto dto) {
        Contract contract = new Contract();
        //属性拷贝
        BeanUtils.copyProperties(dto.getCheckInContractDto(), contract);
        //增加属性信息
        contract.setContractNumber(contractNo);
        contract.setElderId(elder.getId());
        contract.setElderName(elder.getName());
        // 状态、开始时间、结束时间
        // 签约时间小于等于当前时间，合同生效中
        LocalDateTime checkInStartTime = dto.getCheckInConfigDto().getStartDate();
        LocalDateTime checkInEndTime = dto.getCheckInConfigDto().getEndDate();
        contract.setStartDate(checkInStartTime);
        contract.setEndDate(checkInEndTime);
        //如果开始时间2.8在当前时间2.6之后说明合同还没生效，状态为0
        Integer status = checkInStartTime.isAfter(LocalDateTime.now()) ? 0:1 ;
        contract.setStatus(status);
        contractMapper.insert(contract);
    }

    /**
     * 新增或更新老人信息
     *
     * @param bed
     * @param dto
     */
    private Elder insertOrUpdateElder(Bed bed, CheckInElderDto dto) {
        //1. 准备老人数据
        Elder elder = new Elder();
        //属性拷贝
        BeanUtils.copyProperties(dto, elder);
        //设置一些参数
        elder.setBedNumber(bed.getBedNumber());
        elder.setBedId(bed.getId());
        elder.setStatus(1);
        //2. 在数据库中查询老人信息(身份证号、状态不为1)、
        LambdaQueryWrapper<Elder> queryWrapper = new LambdaQueryWrapper<Elder>();
        queryWrapper.eq(Elder::getIdCardNo, elder.getIdCardNo())
                   .ne(Elder::getStatus, 1);
        //这是数据库的老人数据
        Elder elderDb = elderMapper.selectOne(queryWrapper);
        //如果数据库中老人数据不为空
        if (ObjectUtil.isNotEmpty(elderDb)){
            //修改
            elderMapper.updateById(elder);
        }else {
            //新增
            elderMapper.insert(elder);
        }
        return elder;
    }
}
