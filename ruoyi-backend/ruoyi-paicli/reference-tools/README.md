# 原项目工具脚本参考

本目录原样保留来源项目 `tools/` 的脚本，逐文件来源和摘要见 [source-assets-manifest.json](../distribution/source-assets-manifest.json)。`sync-articles-to-javabetter.sh` 涉及外部文章同步；`redfox-dashboard/generate_ai_dashboard.py` 是来源素材生成脚本。本次未执行脚本、未访问其外部站点，也未将它们加入产品默认执行路径。此处内容不构成对写入外部系统、发布或发送消息的授权。


2026-12-06 已补齐 `plugins/paiwarp-dsh/` 与 `plugins/paiwarp-creator/` 的配套 JavaScript／Python、测试、前端资源和许可证。它们是原参考工程面向 DeepSeek Harness 的独立插件，源码保留在本目录；未安装、未运行、未注册到若依工具或网页终端，不属于中心许可执行器。原教程复跑、文章替图和外部同步仍只作为参考，不能凭源码存在视为已获外部操作授权。


单工程旧路径只保留在教程复跑参考：`plugins/paiwarp-creator/creator_chapter2.py`／`creator_runner.py` 与 `plugins/paiwarp-dsh/archive/chapter-one/` 仍描述原 `pom.xml + src` 临时工程和 `target/paicli-1.0-SNAPSHOT.jar`。这些脚本不适用于直接运行本次五模块工程，也不作为新版已验证入口；需要使用新版产品时进入[原生分发说明](../distribution/README.md)选择固定 local／center 包装。`benchmark-d5-control.py` 由调用者显式提供 `--source` 数据根；dashboard／文章同步属于学习素材工具，不列入产品默认运行链。
