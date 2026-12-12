# 引入jdk1.8.201基础容器
FROM mg-images-registry-vpc.cn-shenzhen.cr.aliyuncs.com/jdk/jdku8201
MAINTAINER INC.GZMGSS
# 定义容器中的jar包名
ENV JAR_NAME=meetchat-api.jar
# 定义生产环境
ENV spring.profiles.active=prod
# jvm配置
ENV JAVA_OPTS="-server \
-Xms2g \
-Xmx2g \
-XX:MetaspaceSize=256m \
-XX:MaxMetaspaceSize=256m \
-Xmn256m \
-Xss256k \
-XX:+AlwaysPreTouch \
-XX:SurvivorRatio=8 \
-XX:+UseConcMarkSweepGC \
-XX:+CMSParallelRemarkEnabled \
-XX:+ScavengeBeforeFullGC \
-XX:+CMSScavengeBeforeRemark \
-XX:MaxTenuringThreshold=6 \
-XX:+UseCMSInitiatingOccupancyOnly \
-XX:CMSInitiatingOccupancyFraction=70"

# 创建日志文件夹
RUN bash -c "mkdir -p /logs && touch /${JAR_NAME}"

# 修改时区
RUN echo 'Asia/Shanghai' >/etc/timezone

# 复制jar到容器
ADD ./target/*.jar ${JAR_NAME}

# 复制ip.dat文件到opt目录
COPY ./ip.dat /opt/ip.dat

# 启动jar
ENTRYPOINT java ${JAVA_OPTS} -Djava.security.egd=file:/dev/./urandom -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8 -DLOG_HOME=/logs -jar /${JAR_NAME}

