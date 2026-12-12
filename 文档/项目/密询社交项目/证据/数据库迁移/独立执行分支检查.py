"""仅合成数据和mock，不读取.env、不调用MySQL/icacls。"""
from pathlib import Path
import contextlib, importlib.util, io, json, subprocess, sys, tempfile, unittest
from unittest.mock import patch
ROOT=Path(__file__).resolve().parents[5]
sys.path.insert(0,str(ROOT/"scripts/mixun"))
spec=importlib.util.spec_from_file_location("reviewed_migration",ROOT/"scripts/mixun/migrate_database.py")
m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
class MigrationExecutionReview(unittest.TestCase):
 def fixture(self):
  return ({"host":"localhost","port":3306,"database":"ry-vue","user":"fixture"},{}),{"sourceSha256":m.APPROVED_SOURCE_SHA256,"target":{"host":"localhost","port":3306,"database":"ry-vue"},"expectedRows":{"w_user":1}}
 def execute_case(self,failure=None):
  connection,report=self.fixture()
  with tempfile.TemporaryDirectory() as name:
   folder=Path(name)
   def run(args,**kw):
    if "mysqldump" in args[0]:
     kw["stdout"].write(b"-- fixture schema");return subprocess.CompletedProcess(args,0)
    text=kw["stdin"].read().decode("utf8")
    assert "STRICT_ALL_TABLES,NO_AUTO_VALUE_ON_ZERO" in text
    assert text.index("START TRANSACTION")<text.index("INSERT")<text.index("UPDATE `w_user` SET `session_key`=NULL")<text.index("COMMIT")
    return subprocess.CompletedProcess(args,1 if failure=="data" else 0)
   def query(sql,**kw):
    self.assertIs(connection,kw["connection"])
    if "CREATE TABLE" in sql:
     if failure=="ddl":raise RuntimeError("fixture DDL failure")
     return ""
    return "w_user\t1\n"
   with patch.object(m,"private_directory",return_value=folder),patch.object(m,"mysql",side_effect=query),patch.object(m.subprocess,"run",side_effect=run),patch.object(m,"platform_connection",side_effect=AssertionError("must not reload config")),patch.object(m,"ROOT",folder),patch.object(m,"REPORT",folder/"preview.json"),contextlib.redirect_stdout(io.StringIO()):
    if failure:
     with self.assertRaises(RuntimeError):m.execute({"w_user":"CREATE TABLE `w_user` (`session_key` TEXT) ENGINE=InnoDB"},{"w_user":["INSERT INTO `w_user` VALUES ('fixture')"]},report,connection)
    else:m.execute({"w_user":"CREATE TABLE `w_user` (`session_key` TEXT) ENGINE=InnoDB"},{"w_user":["INSERT INTO `w_user` VALUES ('fixture')"]},report,connection)
   state=json.loads((folder/"execution.json").read_text(encoding="utf8"))
   if failure=="ddl":
    self.assertEqual("w_user",state["pendingTable"]);self.assertEqual([],state["createdTables"]);self.assertEqual("ddl-failed-verify-pending-table-before-resume",state["state"])
   elif failure=="data":self.assertEqual("data-transaction-failed-verify-before-resume",state["state"])
   else:self.assertEqual("verified",state["state"]);self.assertEqual({"w_user":1},state["actualRows"])
 def test_verified_snapshot_and_sensitive_clear_before_commit(self):self.execute_case()
 def test_ddl_failure_records_pending_table(self):self.execute_case("ddl")
 def test_data_failure_not_verified(self):self.execute_case("data")
 def test_target_mismatch_stops_before_files_or_db(self):
  connection,report=self.fixture();report["target"]["port"]=3307
  with patch.object(m,"private_directory") as private,patch.object(m,"mysql") as query:
   with self.assertRaises(RuntimeError):m.execute({},{},report,connection)
   private.assert_not_called();query.assert_not_called()
if __name__=="__main__":unittest.main(verbosity=2)
