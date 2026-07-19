package io.github.jpfast.common.data.util.page;

import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.core.util.page.PageReq;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.Collections;
import java.util.List;

/**
 * @author zhaoyahui
 * @date 2024/1/24 18:05
 * @desc
 */
public class PageUtil {

    public static <P> PageRes<P> resultPageMp(IPage<P> p){
        // 1. 非空校验
        List<P> records = p.getRecords();
        if(records == null || records.isEmpty()){
            // 无数据，返回空结*
            return new PageRes<>(p.getTotal(), p.getPages(), Collections.emptyList());
        }
        // 3. 封装返回
        return new PageRes<>(p.getTotal(), p.getPages(), records);
    }
//    /**
//     * *MyBatis Plus 的分页结果转换为 VO 的分页结*
//     * @param p MyBatis Plus 的分页结*
//     * @param voClass 目标 VO 类型的字节码
//     * @param <V> 目标 VO 类型
//     * @param <P> 原始*PO 类型
//     * @return VO 的分页结*
//     */
//    public static <V, P> PageRes<V> of(Page<P> p, Class<V> voClass){
//        // 1. 非空校验
//        List<P> records = p.getRecords();
//        if(records == null || records.isEmpty()){
//            // 无数据，返回空结*
//            return empty(p);
//        }
//        // 2. 数据转换
//        List<V> vos = BeanUtil.copyToList(records, voClass);
//        // 3. 封装返回
//        return new PageRes<>(p.getTotal(), p.getPages(), vos);
//    }
//
//
//    /**
//     * *Mybatis Plus分页结果转为 VO分页结果，允许用户自定义 PO*VO的转换方*
//     * @param p Mybatis Plus的分页结*
//     * @param convertor PO *VO的转换函*
//     * @param <V> 目标 VO 类型
//     * @param <P> 原始 PO 类型
//     * @return VO 的分页结*
//     */
//    public static <V, P> PageRes<V> of(Page<P> p, Function<P, V> convertor){
//        // 1. 非空校验
//        List<P> records = p.getRecords();
//        if(records == null || records.isEmpty()){
//            // 无数据，返回空结*
//            return empty(p);
//        }
//        // 2. 数据转换
//        List<V> vos = records.stream().map(convertor).collect(Collectors.toList());
//        // 3. 封装返回
//        return new PageRes<>(p.getTotal(), p.getPages(), vos);
//    }


    public static <T> LambdaQueryWrapper<T> getQueryWrapper(T entity) {
        return new LambdaQueryWrapper<T>(entity);
    }
    public static <T> com.baomidou.mybatisplus.extension.plugins.pagination.Page<T> getPageMp(PageReq pageReq) {
        return new com.baomidou.mybatisplus.extension.plugins.pagination.Page<T>(pageReq.getPageNo(), pageReq.getPageSize());
    }
}
