package com.ruoyi.paicli.service;
import com.ruoyi.paicli.domain.PcException;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class PcSkillReferencesPolicyTest {
    @Test void traversalAliasesHiddenFilesAndNonMarkdownWritesAreRejected(){
        for(String file:List.of("../secret.md","references/../secret.md","references/.hidden.md","references/a//b.md","references/a.txt","SKILL.md","references/a/b/c/d/e.md","references/evil\\file.md"))
            assertThrows(PcException.class,()->PcSkillReferences.path(file,true),file);
        assertEquals("references/site/a.md",PcSkillReferences.path("references/site/a.md",true));
        assertEquals("SKILL.md",PcSkillReferences.path("SKILL.md",false));
        assertEquals("references",PcSkillReferences.path("references",false));
        assertEquals("scripts/check.py",PcSkillReferences.path("scripts/check.py",false));
        assertEquals(".",PcSkillReferences.path(".",false));
        assertEquals("content",PcSkillReferences.files(Map.of("assets/data.json","content"),false).get("assets/data.json"));
        assertEquals("value",PcSkillReferences.files(Map.of("references/a.json","value"),false).get("references/a.json"));
        assertThrows(PcException.class,()->PcSkillReferences.files(Map.of("references/a.json","value"),true));
    }
    @Test void writeAndReadLimitsRemainBounded(){
        assertThrows(PcException.class,()->PcSkillReferences.validateArguments("save_skill_reference",Map.of("name","s","file","references/a.md","content","x".repeat(8001))));
        assertThrows(PcException.class,()->PcSkillReferences.files(Map.of("references/a.md","界".repeat(22000))));
        assertThrows(PcException.class,()->PcSkillReferences.validateArguments("load_skill",Map.of("name","s","file","references/a.md","offset",0)));
        assertThrows(PcException.class,()->PcSkillReferences.validateArguments("load_skill",Map.of("name","s","file","references/a.md","limit",2001)));
        Map<String,String> all=new HashMap<>();for(int i=0;i<65;i++)all.put("references/f"+i+".md","ok");assertThrows(PcException.class,()->PcSkillReferences.files(all));
    }
    @Test void catalogueRegistersTheActualNewSchemaAndWriteApproval(){
        var definition=PcToolCatalogue.definition("save_skill_reference");assertNotNull(definition);assertTrue(PcToolPolicy.BUILTIN.contains("save_skill_reference"));assertFalse(PcToolPolicy.READONLY.contains("save_skill_reference"));assertEquals("skills",definition.get("capability"));assertEquals(true,definition.get("approvalRequired"));
        assertThrows(PcException.class,()->PcToolCatalogue.validate(Map.of("name","s","file","references/a.md","content","ok","overwrite","true"),PcJson.object(definition,"inputSchema")));
    }
    @Test void catalogueKeepsAllEighteenToolsAndNewPagingEnums(){
        assertEquals(18,PcToolPolicy.BUILTIN.size());for(String name:PcToolPolicy.BUILTIN){assertNotNull(PcToolCatalogue.definition(name),name);assertEquals(false,PcJson.object(PcToolCatalogue.definition(name),"inputSchema").get("additionalProperties"),name);}
        Map<String,Object> grep=PcJson.object(PcToolCatalogue.definition("grep_code"),"inputSchema"),props=PcJson.object(grep,"properties");assertTrue(props.keySet().containsAll(Set.of("output_mode","offset","head_limit")));assertEquals(List.of("content","files_with_matches","count"),PcJson.object(props,"output_mode").get("enum"));
        Map<String,Object> create=PcJson.object(PcJson.object(PcToolCatalogue.definition("create_project"),"inputSchema"),"properties");assertEquals(List.of("java","python","node"),PcJson.object(create,"type").get("enum"));
        Map<String,Object> memory=PcJson.object(PcJson.object(PcToolCatalogue.definition("save_memory"),"inputSchema"),"properties");assertEquals(List.of("project","global"),PcJson.object(memory,"scope").get("enum"));
        PcToolCatalogue.validate(Map.of("pattern","needle","output_mode","count","offset",3,"head_limit",20),grep);
        assertThrows(PcException.class,()->PcToolCatalogue.validate(Map.of("pattern","needle","output_mode","unknown"),grep));
    }
}
