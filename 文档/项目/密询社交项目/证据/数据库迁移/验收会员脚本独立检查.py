"""合成样本+替身：不读.env、不访问真实DB、不公开密码。"""
from pathlib import Path
import contextlib,importlib.util,io,json,sys,tempfile,unittest,re,hashlib
from unittest.mock import patch
ROOT=Path(__file__).resolve().parents[5];sys.path.insert(0,str(ROOT/"scripts/mixun"))
spec=importlib.util.spec_from_file_location("uat_review",ROOT/"scripts/mixun/prepare_uat_members.py");m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
class UatPreparationReview(unittest.TestCase):
 def run_case(self,case):
  with tempfile.TemporaryDirectory() as name:
   root=Path(name);private=root/"private";private.mkdir();public=root/"文档/项目/密询社交项目/证据";public.mkdir(parents=True)
   conn=({"host":"localhost","port":3307 if case=="wrong-target" else 3306,"database":"ry-vue","user":"fixture"},{})
   calls=[];scripts=[]
   def query(sql,**kw):
    self.assertIs(conn,kw["connection"]);calls.append(sql)
    if "information_schema.tables" in sql:return "\n".join(["InnoDB"]*5)
    if "information_schema.columns" in sql:
     return "\n".join(["w_user\tuid\tint","w_user\tshare_uid\tbigint","w_chat_message_1\tfrom_uid\tbigint","w_chat_message_1\tto_uid\tbigint","w_user_look_record\trelated_uid\tbigint","w_user_complain_info\treported_uid\tbigint","w_user_intercept\ttarget_uid\tbigint","w_mixun_chat_request\tsender_uid\tbigint","w_mixun_chat_delivery\trecipient_uid\tbigint","w_follow\tuser_id\tbigint","w_follow\tfollow_user_id\tbigint","w_follow_cancel\tcancel_user_id\tbigint","w_user_info\tuid\tint","w_user_info\tadmin_uid\tbigint","sys_user\tuid\tint"])
    if sql.startswith("SELECT COUNT(*) FROM w_user"):return "0"
    if "START TRANSACTION" in sql:
     scripts.append(sql)
     self.assertTrue("GET_LOCK(" in sql);self.assertTrue("CREATE TEMPORARY TABLE" in sql)
     self.assertEqual(3,sql.count("INSERT INTO w_user("));self.assertEqual(3,sql.count("INSERT INTO w_user_info("));self.assertEqual(3,sql.count("INSERT INTO w_user_wallet_balance("))
     self.assertTrue(not re.search(r"(?:UPDATE|DELETE|INSERT INTO sys_|INSERT INTO w_user_auth_info)",sql),"写入范围异常；不输出SQL")
     self.assertTrue("w_user_auth_info" in sql,"新uid不得继承旧认证；不输出SQL")
     self.assertLess(sql.index("w_user_auth_info"),sql.index("INSERT INTO w_user_info("))
     for table,column in [("w_chat_message_1","from_uid"),("w_chat_message_1","to_uid"),("w_user","share_uid"),("w_user_look_record","related_uid"),("w_user_complain_info","reported_uid"),("w_user_intercept","target_uid"),("w_mixun_chat_request","sender_uid"),("w_mixun_chat_delivery","recipient_uid"),("w_follow","user_id"),("w_follow","follow_user_id"),("w_follow_cancel","cancel_user_id")]:
      fragment="`"+table+"` WHERE `"+column+"`=@mixun_uat_uid_A"
      self.assertTrue(fragment in sql,"会员引用guard缺失；不输出SQL")
      self.assertLess(sql.index(fragment),sql.index("INSERT INTO w_user_info("))
     for excluded in ["`w_user` WHERE `uid`=","`sys_user`","`admin_uid`"]:self.assertTrue(excluded not in sql,"不能把本行或平台操作者当历史会员")
     if case=="transaction-failure":raise RuntimeError("fixture failure")
     return ""
    self.assertIn("WHERE u.mixun_id IN (",sql);self.assertNotIn(" LIKE ",sql)
    members=json.loads((private/"uat-members.json").read_text(encoding="utf8"))["members"]
    rows=[]
    for index,(alias,member) in enumerate(members.items()):
     state=["0"]*7+["1","1"]
     if case=="bad-postcondition" and index==0:state[2]="1"
     rows.append(str(100+index)+"\t"+member["mixunId"]+"\t"+"\t".join(state))
    return "\n".join(rows)
   stdout=io.StringIO()
   with patch.object(m,"ROOT",root),patch.object(m,"COORDINATOR",root/"coordinator.json"),patch.object(m,"platform_connection",return_value=conn),patch.object(m,"private_directory",return_value=private),patch.object(m,"mysql",side_effect=query),patch.object(sys,"argv",["fixture"]+([] if case=="plan" else ["--execute-reviewed-plan"])),contextlib.redirect_stdout(stdout):
    if case in ["wrong-target","transaction-failure","bad-postcondition"]:
     with self.assertRaises(RuntimeError):m.main()
    else:m.main()
    if case=="success":
     before=len(calls)
     with self.assertRaises(RuntimeError):m.main()
     self.assertEqual(before,len(calls),"repeat must not reach DB")
   if case in ["plan","wrong-target"]:self.assertFalse(calls);self.assertFalse((private/"uat-members.json").exists());return
   credentials=json.loads((private/"uat-members.json").read_text(encoding="utf8"))
   for member in credentials["members"].values():self.assertTrue(member["password"] not in stdout.getvalue(),"公开输出不得含凭据；已抑制内容")
   public_file=public/"本地验收样本.json"
   if case=="success":
    self.assertEqual("committed",credentials["status"]);self.assertTrue(public_file.exists())
    public_text=public_file.read_text(encoding="utf8")
    for member in credentials["members"].values():self.assertTrue(member["password"] not in public_text,"公开证据不得含凭据；已抑制内容")
    hashes=re.findall(r"'([$]2[aby][$][^']+)'",scripts[0]);self.assertEqual(3,len(hashes))
    for member,encoded in zip(credentials["members"].values(),hashes):self.assertTrue(m.bcrypt.checkpw(member["password"].encode(),encoded.encode()))
   else:self.assertFalse(public_file.exists());self.assertEqual("pending",json.loads((root/"coordinator.json").read_text())["status"])
 def test_plan_has_no_db_or_credentials(self):self.run_case("plan")
 def test_exact_three_zero_samples_password_privacy_and_repeat_stop(self):self.run_case("success")
 def test_transaction_failure_keeps_pending(self):self.run_case("transaction-failure")
 def test_bad_postcondition_never_reports_success(self):self.run_case("bad-postcondition")
 def test_wrong_target_stops_before_db(self):self.run_case("wrong-target")
if __name__=="__main__":unittest.main(verbosity=2)
