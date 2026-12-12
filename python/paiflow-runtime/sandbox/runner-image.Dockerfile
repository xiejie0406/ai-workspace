# 构建方须传入已核对的Python基础镜像digest；不在源码中猜测或自动升级镜像。
ARG PYTHON_BASE
FROM ${PYTHON_BASE}
COPY container_entry.py /opt/paiflow/container_entry.py
USER 65532:65532
WORKDIR /tmp
# 实际Job命令由网关固定为容器内监督入口，源码只走stdin；墙钟/输出限制不依赖网关存活。
# Docker创建时另外强制network=none/read-only/cap-drop/pids/memory/cpu/tmpfs。
ENTRYPOINT []
CMD ["python", "-I", "-B", "/opt/paiflow/container_entry.py"]
