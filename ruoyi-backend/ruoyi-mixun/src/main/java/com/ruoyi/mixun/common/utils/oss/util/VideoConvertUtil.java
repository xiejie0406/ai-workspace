package com.ruoyi.mixun.common.utils.oss.util;//package cn.yuliao520.starter.oss.util;
//
//import lombok.extern.slf4j.Slf4j;
//import org.bytedeco.ffmpeg.global.avcodec;
//import org.bytedeco.ffmpeg.global.avutil;
//import org.bytedeco.javacv.*;
//
//import java.io.File;
//import java.util.Objects;
//
///**
// * @author Zhang Rui Qun
// * @email zhangruiqun@yuliao520.cn
// * @date 2022/9/13
// **/
//@Slf4j
//public class VideoConvertUtil {
//
//    private static final int CONVERT_HEIGHT = 960;
//    private static final String CONVERT_FORMAT = "mp4";
//
//    public static void convert(File inputFile, String outputFile) throws Exception {
//        convert(FFmpegFrameGrabber.createDefault(inputFile), outputFile);
//    }
//
//    public static void convert(String inputFile, String outputFile) throws Exception {
//        convert(FFmpegFrameGrabber.createDefault(inputFile), outputFile);
//    }
//
//    private static void convert(FFmpegFrameGrabber grabber, String outputFile) throws Exception {
//        FFmpegLogCallback.set();
//
//        Frame capturedFrame;
//        FFmpegFrameRecorder recorder = null;
//
//        try {
//            grabber.start();
//            log.info("转码开始 videoCodec:{}", grabber.getVideoCodec());
//
//            int convertWidth = CONVERT_HEIGHT * grabber.getImageWidth() / grabber.getImageHeight();
//            if (convertWidth % 2 == 1) {
//                convertWidth++;
//            }
//
//            log.info("h:{}, w:{}", CONVERT_HEIGHT, convertWidth);
//            recorder = new FFmpegFrameRecorder(outputFile, convertWidth, CONVERT_HEIGHT, grabber.getAudioChannels());
//
//            //recorder.setVideoCodec(avcodec.AV_CODEC_ID_MPEG4);
//            recorder.setFormat(CONVERT_FORMAT);
//            // 视频帧率(保证视频质量的情况下最低25，低于25会出现闪屏)
//            recorder.setFrameRate(grabber.getFrameRate());
//            // 关键帧间隔，一般与帧率相同或者是视频帧率的两倍
////            recorder.setGopSize(grabber.getFrameRate());
//            //视频编码属性配置 H.264 H.265 MPEG
//            recorder.setVideoCodec(avcodec.AV_CODEC_ID_H264);
//            //设置视频比特率,单位:b
////            recorder.setVideoBitrate(grabber.getVideoBitrate());
////            recorder.setAspectRatio(grabber.getAspectRatio());
//            // yuv420p,像素
//            recorder.setPixelFormat(avutil.AV_PIX_FMT_YUV420P);
//            //设置视频质量
////            recorder.setVideoQuality(avutil.FF_LAMBDA_MAX);
//            recorder.setVideoQuality(avutil.FF_LAMBDA_SHIFT);
//
//
//            /**
//             * 该参数用于降低延迟 参考FFMPEG官方文档：https://trac.ffmpeg.org/wiki/StreamingGuide
//             * 官方原文参考：ffmpeg -f dshow -i video="Virtual-Camera" -vcodec libx264
//             * -tune zerolatency -b 900k -f mpegts udp://10.1.0.102:1234
//             */
//
//            recorder.setVideoOption("tune", "zerolatency");
//            /**
//             * 权衡quality(视频质量)和encode speed(编码速度) values(值)：
//             * ultrafast(终极快),superfast(超级快), veryfast(非常快), faster(很快), fast(快),
//             * medium(中等), slow(慢), slower(很慢), veryslow(非常慢)
//             * ultrafast(终极快)提供最少的压缩（低编码器CPU）和最大的视频流大小；而veryslow(非常慢)提供最佳的压缩（高编码器CPU）的同时降低视频流的大小
//             * 参考：https://trac.ffmpeg.org/wiki/Encode/H.264 官方原文参考：-preset ultrafast
//             * as the name implies provides for the fastest possible encoding. If
//             * some tradeoff between quality and encode speed, go for the speed.
//             * This might be needed if you are going to be transcoding multiple
//             * streams on one machine.
//             */
//            recorder.setVideoOption("preset", "slower");
//
//            /**
//             * 参考转流命令: ffmpeg
//             * -i'udp://localhost:5000?fifo_size=1000000&overrun_nonfatal=1' -crf 30
//             * -preset ultrafast -acodec aac -strict experimental -ar 44100 -ac
//             * 2-b:a 96k -vcodec libx264 -r 25 -b:v 500k -f flv 'rtmp://<wowza
//             * serverIP>/live/cam0' -crf 30
//             * -设置内容速率因子,这是一个x264的动态比特率参数，它能够在复杂场景下(使用不同比特率，即可变比特率)保持视频质量；
//             * 可以设置更低的质量(quality)和比特率(bit rate),参考Encode/H.264 -preset ultrafast
//             * -参考上面preset参数，与视频压缩率(视频大小)和速度有关,需要根据情况平衡两大点：压缩率(视频大小)，编/解码速度 -acodec
//             * aac -设置音频编/解码器 (内部AAC编码) -strict experimental
//             * -允许使用一些实验的编解码器(比如上面的内部AAC属于实验编解码器) -ar 44100 设置音频采样率(audio sample
//             * rate) -ac 2 指定双通道音频(即立体声) -b:a 96k 设置音频比特率(bit rate) -vcodec libx264
//             * 设置视频编解码器(codec) -r 25 -设置帧率(frame rate) -b:v 500k -设置视频比特率(bit
//             * rate),比特率越高视频越清晰,视频体积也会变大,需要根据实际选择合理范围 -f flv
//             * -提供输出流封装格式(rtmp协议只支持flv封装格式) 'rtmp://<FMS server
//             * IP>/live/cam0'-流媒体服务器地址
//             */
//            recorder.setVideoOption("crf", "28");
//            // 2000 kb/s, 720P视频的合理比特率范围
//            recorder.setVideoBitrate(2048000);
//
//
////            // 设置音频通用编码格式
//            recorder.setAudioCodec(avcodec.AV_CODEC_ID_AAC);
////            //设置音频比特率,单位:b (比特率越高，清晰度/音质越好，当然文件也就越大 128000 = 182kb)
////            recorder.setAudioBitrate(grabber.getAudioBitrate());
////            recorder.setAudioOptions(grabber.getAudioOptions());
//
//            // 不可变(固定)音频比特率
////            recorder.setAudioOption("crf", "0");
//            // 最高质量
////            recorder.setAudioQuality(0);
//            // 音频比特率
//            recorder.setAudioBitrate(153600);
//            // 音频采样率
//            recorder.setSampleRate(44100);
//            // 双通道(立体声)
////            recorder.setAudioChannels(2);
//
//            recorder.start();
//
//            while (true) {
//                capturedFrame = grabber.grabFrame();
//
//                if (Objects.isNull(capturedFrame)) {
//                    log.info("转码完成");
//                    break;
//                }
//
//                try {
////                    recorder.setTimestamp(grabber.getTimestamp());
//                    recorder.record(capturedFrame);
//
//                } catch (FrameRecorder.Exception e) {
////                    e.printStackTrace();
//                }
//            }
//            recorder.flush();
//
//        } catch (Exception e) {
//            e.printStackTrace();
//            log.error("FrameRecorder异常", e);
//        } finally {
//            try {
//                grabber.close();
//            } catch (FrameGrabber.Exception e) {
//                log.error("frameGrabber.close异常", e);
//            }
//
//            if (recorder != null) {
//                try {
//                    recorder.close();
//                } catch (Exception e) {
//                    log.error("recorder.close异常", e);
//                }
//            }
//        }
//    }
//
//    public static void main(String[] args) {
//        long startTime = System.currentTimeMillis();
//        String url = "D:\\Documents\\docs\\28.mp4";
//        String videoSavePath = "D:\\Documents\\docs\\save.mp4";
//        try {
//            VideoConvertUtil.convert(url, videoSavePath);
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
//        long endTime = System.currentTimeMillis();
//        System.out.println("耗时：" + (endTime - startTime));
//    }
//
//}
