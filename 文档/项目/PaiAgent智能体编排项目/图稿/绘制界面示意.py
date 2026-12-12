"""生成迁移设计线框图；图中均为示意数据，不是实际产品截图。"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent
im = Image.new('RGB', (1600, 1160), '#f1f4f8')
d = ImageDraw.Draw(im)

def text(x, y, value, size=18, color='#263445', bold=False):
    face = 'msyhbd.ttc' if bold else 'msyh.ttc'
    font = ImageFont.truetype('C:/Windows/Fonts/' + face, size)
    d.text((x, y), value, font=font, fill=color)

def box(x, y, w, h, fill='white', border='#dce3ec', radius=8):
    d.rounded_rectangle((x, y, x+w, y+h), radius=radius, fill=fill, outline=border, width=1)

def button(x, y, w, label, primary=False):
    box(x, y, w, 36, '#2468cc' if primary else 'white', '#2468cc' if primary else '#dce3ec', 5)
    text(x+13, y+6, label, 16, 'white' if primary else '#344256')

def node(x, y, label, caption, selected=False):
    box(x, y, 188, 80, '#f1f7ff' if selected else 'white', '#2468cc' if selected else '#bfcddb')
    d.rectangle((x, y+12, x+4, y+67), fill='#2468cc')
    text(x+16, y+13, label, 18, bold=True)
    text(x+16, y+46, caption, 14, '#627389')
    d.ellipse((x+87, y-4, x+99, y+8), fill='white', outline='#7187a0', width=2)
    d.ellipse((x+87, y+73, x+99, y+85), fill='white', outline='#7187a0', width=2)

def arrow(points):
    d.line(points, fill='#7c91aa', width=3)
    x,y=points[-1]
    d.polygon([(x-6,y-9),(x+6,y-9),(x,y)],fill='#7c91aa')

text(32, 22, 'PaiAgent → 若依：完整能力接入设计', 28, bold=True)
text(32, 65, '方案 1.0 · 2026-12-06 · 默认 Vue 接入示意 · 不是产品运行截图', 17, '#627389')
box(24, 109, 1552, 770, border='#cbd5e1')
d.rectangle((25,110,201,878),fill='#26384e')
text(44,132,'若依管理平台',21,'white',True)
text(45,190,'工作台',18,'#c4d0dd')
box(35,237,156,42,'#2468cc','#2468cc',5)
text(49,246,'智能体编排',18,'white',True)
for y,label in [(308,'工作流'),(361,'模型配置'),(414,'知识库'),(467,'MCP 工具'),(520,'执行记录')]:
    text(60,y,label,18,'white' if y==308 else '#c4d0dd')
text(43,811,'平台授权菜单',15,'#c4d0dd')
text(43,839,'三种布局均需兼容',13,'#c4d0dd')

text(226,131,'智能体编排 / 工作流 / 知识问答与播客',20,bold=True)
text(1360,135,'用户：运营人员',16,'#627389')
d.line((202,175,1575,175),fill='#dce3ec')
text(226,191,'知识问答与播客',22,bold=True)
text(226,226,'版本 12 · 已保存    |    执行引擎：DAG',16,'#627389')
button(1161,196,108,'执行记录')
button(1281,196,116,'保存流程')
button(1409,196,136,'运行 / 调试',True)

box(220,266,216,414,fill='#fafbfd')
text(239,280,'节点库',19,bold=True)
text(239,314,'拖入画布，配置参数',14,'#627389')
for y,label in [(353,'输入 / 输出'),(408,'大模型 · ReAct'),(463,'条件分支'),(518,'语音合成'),(573,'图片 / 视频')]:
    box(236,y,184,41)
    text(251,y+9,label,16)
text(239,633,'知识、记忆和工具',14,'#627389')
text(239,655,'可在模型节点中配置',14,'#627389')

box(448,266,728,414,fill='#f6f8fc')
for x in range(462,1170,22):
    for y in range(277,680,22):
        d.ellipse((x,y,x+1,y+1),fill='#ced8e5')
node(508,294,'输入','主题、检索问题')
node(782,410,'大模型','ReAct · 知识库 · 技能',True)
node(508,563,'输出','文本与引用来源')
node(782,563,'语音合成','可选：生成播客音频')
arrow([(602,379),(602,396),(876,396),(876,410)])
arrow([(876,495),(876,538),(602,538),(602,563)])
arrow([(876,495),(876,563)])
box(1046,586,109,72,fill='#e9eef5')
text(1060,611,'画布缩略图',13,'#627389')
text(463,648,'－    100%    ＋     适应视图',14,'#627389')

box(1188,266,366,414)
text(1207,282,'节点配置 · 大模型',19,bold=True)
text(1207,322,'模型配置',15,'#627389')
box(1206,348,329,37,fill='#f8fafc')
text(1220,355,'已授权文本模型（选择）',16)
text(1207,400,'提示词',15,'#627389')
box(1206,426,329,53,fill='#f8fafc')
text(1220,437,'根据检索资料回答 {{question}}',15)
text(1207,496,'知识库：产品资料      技能：播客',15)
text(1207,533,'工具：联网搜索        最大步数：5',15)
text(1207,570,'启用记忆召回',15)
d.rectangle((1327,576,1340,589),outline='#627389',width=1)
text(1207,606,'凭据由服务端托管，不展示密钥',14,'#627389')
button(1207,635,124,'应用到节点')

box(220,692,1334,169)
text(239,706,'运行详情 · 示例运行',19,bold=True)
text(1149,708,'连接正常 · 运行中',16,'#2468cc')
d.line((238,743,1534,743),fill='#dce3ec')
text(239,757,'输入  成功   →   大模型  运行中   →   输出  等待',17)
text(239,796,'正在检索产品资料；来源、工具调用和最终输出将在此展开。',16,'#627389')
text(239,825,'关闭详情不会取消任务；取消后以服务端状态为准。',14,'#627389')
button(1390,790,140,'申请取消运行')

text(32,903,'关键状态与处理',23,bold=True)
states=[
    (32,'配置不可用','模型无权限或已停用。','禁用运行，保留已编辑参数。','#fff6e6','#8a5700'),
    (425,'连接中断','按原运行编号重新连接。','继续读取结果，不重复创建任务。','#eef5ff','#2468cc'),
    (818,'节点执行失败','展示输入、错误与原运行。','核对副作用后，从允许节点恢复。','#fff0f0','#b93636'),
    (1211,'版本冲突','流程已被他人修改。','对照新版本处理，不覆盖新内容。','#f2f0ff','#6d4aa4'),
]
for x,title,line1,line2,fill,color in states:
    box(x,949,357,143,fill,fill)
    text(x+17,965,title,19,color,True)
    text(x+17,1005,line1,15)
    text(x+17,1037,line2,15)
text(32,1120,'迁移保留业务能力；原 React 界面可作为另一方案，须单独确认框架例外。',16,'#627389')
im.save(ROOT / '若依接入界面示意.png')
