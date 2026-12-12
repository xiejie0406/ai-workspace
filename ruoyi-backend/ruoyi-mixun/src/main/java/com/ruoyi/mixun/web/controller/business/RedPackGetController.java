package com.ruoyi.mixun.web.controller.business;

import com.ruoyi.mixun.admin.service.business.IRedPackGetService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.mixun.common.utils.StringUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.mixun.model.RedPackGet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * 红包配置领取Controller
 *
 * @author ruoyi
 * @date 2023-03-22
 */
@com.ruoyi.mixun.integration.MixunEnabled
@RestController("com.ruoyi.mixun.web.controller.business.RedPackGetController")
@RequestMapping("/mixun/admin/redPackGet")
public class RedPackGetController extends BaseController {
    @Autowired
    private IRedPackGetService redPackGetService;

    /**
     * 查询红包配置领取列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:redPackGet:list')")
    @GetMapping("/list")
    public TableDataInfo list(RedPackGet redPackGet) {
        startPage();
        List<RedPackGet> list = redPackGetService.selectRedPackGetList(redPackGet);
        return getDataTable(list);
    }

    /**
     * 导入红包配置领取列表
     */
    @PreAuthorize("@ss.hasPermi('mixun:redPackGet:add')")
    @Log(title = "红包链接导入", businessType = BusinessType.IMPORT)
    @PostMapping("/importRedPackUrl")
    public AjaxResult importRedPackUrl(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return AjaxResult.error("请选择非空TXT文件");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase(java.util.Locale.ROOT).endsWith(".txt")) {
            return AjaxResult.error("只支持TXT文件");
        }
        List<RedPackGet> records = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                file.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (StringUtils.isBlank(line)) continue;
                RedPackGet record = new RedPackGet();
                record.setRedPackUrl(line.trim());
                records.add(record);
            }
        } catch (IOException e) {
            return AjaxResult.error("读取TXT文件失败，未导入");
        }
        if (records.isEmpty()) return AjaxResult.error("文件没有可导入的链接");
        return redPackGetService.batchInsertRedPackGet(records)
                ? AjaxResult.success("导入成功") : AjaxResult.error("导入失败");
    }


    @PreAuthorize("@ss.hasPermi('mixun:redPackGet:export')")
    @Log(title = "红包配置领取", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, RedPackGet redPackGet) {
        List<RedPackGet> list = redPackGetService.selectRedPackGetList(redPackGet);
        ExcelUtil<RedPackGet> util = new ExcelUtil<RedPackGet>(RedPackGet.class);
        util.exportExcel(response, list, "红包配置领取数据");
    }



    /**
     * 获取红包配置领取详细信息
     */
    @PreAuthorize("@ss.hasPermi('mixun:redPackGet:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(redPackGetService.selectRedPackGetById(id));
    }

    /**
     * 新增红包配置领取
     */
    @PreAuthorize("@ss.hasPermi('mixun:redPackGet:add')")
    @Log(title = "红包配置领取", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody RedPackGet redPackGet) {
        return toAjax(redPackGetService.insertRedPackGet(redPackGet));
    }

    /**
     * 修改红包配置领取
     */
    @PreAuthorize("@ss.hasPermi('mixun:redPackGet:edit')")
    @Log(title = "红包配置领取", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody RedPackGet redPackGet) {
        return toAjax(redPackGetService.updateRedPackGet(redPackGet));
    }

    /**
     * 删除红包配置领取
     */
    @PreAuthorize("@ss.hasPermi('mixun:redPackGet:remove')")
    @Log(title = "红包配置领取", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(redPackGetService.deleteRedPackGetByIds(ids));
    }
}
