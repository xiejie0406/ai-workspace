"""生成沿用原页面的模拟状态示意，非运行截图、非业务验收证据。"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / '文档/项目/密询社交项目/界面图/模拟支付与提现状态示意.png'
image = Image.new('RGB', (1500, 1000), '#eef1f5')
draw = ImageDraw.Draw(image)
font_file = 'C:/Windows/Fonts/msyh.ttc'


def text(x, y, value, size=23, color='#283244'):
    draw.text((x, y), value, font=ImageFont.truetype(font_file, size), fill=color)


def box(x, y, width, height, fill='#ffffff', outline='#d5dce6', radius=14):
    draw.rounded_rectangle((x, y, x + width, y + height), radius=radius, fill=fill, outline=outline, width=2)


def button(x, y, label, primary=True, width=346):
    box(x, y, width, 56, '#355fe8' if primary else '#ffffff', '#355fe8')
    text(x + 18, y + 12, label, 22, '#ffffff' if primary else '#355fe8')


text(45, 30, '密询：模拟支付与提现状态示意', 34)
text(45, 88, '沿用原充值、提现和后台审核入口；仅说明受影响状态，不是实际运行截图。', 22, '#596579')
for left in (45, 530, 1015):
    box(left, 150, 440, 760)

text(74, 178, '1  充值商品', 28)
box(74, 233, 382, 61, '#fff6df', '#ecd7a4')
text(91, 249, '模拟模式 · 无真实收款', 23, '#865800')
text(74, 326, '选择商品', 24)
box(74, 371, 180, 116, '#f8faff')
box(275, 371, 181, 116, '#f8faff')
text(91, 392, '充值商品', 23)
text(91, 436, '价格 / 积分', 21, '#596579')
text(293, 392, '赠送权益', 23)
text(293, 436, '来自商品配置', 20, '#596579')
text(74, 522, '金额、受益用户和权益', 22)
text(74, 560, '均由服务端核对。', 22)
button(92, 648, '创建模拟订单')
text(74, 744, '正常：生成待确认订单', 21)
text(74, 786, '失败：保留选择并显示原因', 21)

text(559, 178, '2  确认模拟支付', 28)
box(559, 233, 382, 61, '#fff6df', '#ecd7a4')
text(576, 249, '不调起微信 / 支付宝', 22, '#865800')
text(559, 331, '订单号：服务端生成', 22)
text(559, 381, '支付方式：模拟', 22)
text(559, 431, '商品金额：服务端订单快照', 22)
text(559, 502, '确认成功才入账与发放权益；', 21)
text(559, 541, '重复确认只生效一次。', 21)
button(577, 616, '确认模拟支付')
button(577, 692, '取消订单', primary=False)
text(559, 793, '成功：刷新余额、流水和权益', 20)
text(559, 832, '取消 / 失败：不增加余额', 20)

text(1044, 178, '3  模拟提现与审核', 27)
box(1044, 233, 382, 61, '#fff6df', '#ecd7a4')
text(1061, 249, '不真实打款 · 不伪造实名', 21, '#865800')
text(1044, 326, '可提现收益：按原规则计算', 21)
box(1044, 376, 382, 60, '#f8faff')
text(1061, 394, '输入正整数金额（元）', 21, '#596579')
button(1062, 479, '提交模拟提现')
text(1044, 569, '后台沿用原审核页面', 24)
box(1044, 617, 382, 183, '#f8faff')
text(1061, 636, '待审核 · 仅模拟渠道 99', 21)
text(1061, 687, '审核通过 → 模拟出款', 21)
text(1061, 738, '驳回 / 取消 → 按规则返还', 20)
text(1044, 832, '归属、状态、金额和流水由后端校验', 18)

text(45, 943, '设计边界：真实支付通道不迁入；业务验收需另行实际操作、数据核对和截图。', 22, '#596579')
OUT.parent.mkdir(parents=True, exist_ok=True)
image.save(OUT)
print(OUT)
