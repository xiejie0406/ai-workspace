package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import java.io.*;
import java.util.List;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import static org.junit.jupiter.api.Assertions.*;

class BatchInvitationSearchTest {
    MockMultipartFile workbook(boolean formula) throws Exception {
        try(var book=new XSSFWorkbook();var out=new ByteArrayOutputStream()) {var sheet=book.createSheet();sheet.createRow(0).createCell(0).setCellValue("导入说明");sheet.createRow(1).createCell(0).setCellValue("用户名");var cell=sheet.createRow(2).createCell(0);if(formula)cell.setCellFormula("1+1");else cell.setCellValue(" original-user ");book.write(out);return new MockMultipartFile("file","users.xlsx",null,out.toByteArray());}
    }
    @Test void importsOriginalTwoHeaderRowsAndRefusesFormulas() throws Exception {
        assertEquals(List.of("original-user"),BatchInvitationSearchService.read(workbook(false)));
        assertEquals(400,assertThrows(ServiceException.class,()->BatchInvitationSearchService.read(workbook(true))).getCode());
    }
    @Test void resultJoinsByUsernameAndKeepsUnmatchedRowsAsStringCells() throws Exception {
        byte[] bytes=BatchInvitationSearchService.write(List.of("real-user","=unmatched"),List.of(JSONObject.of("uid","ruoyi:42","username","real-user","status",1)),false);
        try(var book=WorkbookFactory.create(new ByteArrayInputStream(bytes))) {var sheet=book.getSheetAt(0);assertEquals("已加入",sheet.getRow(1).getCell(1).getStringCellValue());assertEquals("用户不存在",sheet.getRow(2).getCell(1).getStringCellValue());assertEquals(CellType.STRING,sheet.getRow(2).getCell(0).getCellType());}
    }
}
