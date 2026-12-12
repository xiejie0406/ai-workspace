import React, { useEffect, useRef, useState } from 'react';
import { Modal, message, Input, Button } from 'antd';
import ButtonGroup from '@/components/button-group/button-group';
import type { ButtonConfig } from '@/components/button-group/types';

import styles from './index.module.scss';

import warningImg from '@/assets/imgs/space/warning.png';
import { useSpaceType } from '@/hooks/use-space-type';
import { useNavigate } from 'react-router-dom';
import { readSpaceForDeletion, type SpaceDeletionRead } from '@/services/space';
interface DeleteSpaceModalProps {
  open: boolean;
  onClose: () => void;
  onSubmit: () => void;
}

const DeleteSpaceModal: React.FC<DeleteSpaceModalProps> = ({
  open,
  onClose,
  onSubmit,
}) => {
  const navigate = useNavigate();
  const { deleteSpace, spaceId, deleteSpaceCb, sendCodeForDelete } =
    useSpaceType(navigate);
  const [read, setRead] = useState<SpaceDeletionRead | null>(null);
  const [verifyCode, setVerifyCode] = useState('');
  const [reading, setReading] = useState(false);
  const [sending, setSending] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [sent, setSent] = useState(false);
  const [failure, setFailure] = useState('');
  const epoch = useRef(0);
  const busy = useRef(false);
  useEffect(() => {
    const current = ++epoch.current;
    setRead(null);
    setVerifyCode('');
    setFailure('');
    setSent(false);
    setSending(false);
    setSubmitting(false);
    busy.current = false;
    if (!open) return;
    setReading(true);
    void readSpaceForDeletion()
      .then(value => {
        if (epoch.current === current) setRead(value);
      })
      .catch(error => {
        if (epoch.current === current)
          setFailure(
            error?.message || error?.msg || error?.desc || '空间读取失败'
          );
      })
      .finally(() => {
        if (epoch.current === current) setReading(false);
      });
    return () => {
      epoch.current++;
    };
  }, [open, spaceId]);
  const handleSend = async () => {
    if (!read || busy.current) return;
    const current = epoch.current;
    busy.current = true;
    setSending(true);
    try {
      await sendCodeForDelete(read);
      if (epoch.current !== current) return;
      setSent(true);
      setFailure('');
      message.success('验证码已发送至当前若依账号绑定手机号');
    } catch (error: any) {
      if (epoch.current === current)
        setFailure(
          error?.message || error?.msg || error?.desc || '验证码未确认发送'
        );
    } finally {
      if (epoch.current === current) {
        busy.current = false;
        setSending(false);
      }
    }
  };

  const handleSubmit = async () => {
    if (!read || !sent || busy.current) return;
    const current = epoch.current;
    busy.current = true;
    setSubmitting(true);
    try {
      await deleteSpace({
        spaceId,
        read,
        mobile: '',
        verifyCode,
      });
      if (epoch.current !== current) return;
      message.success('删除空间成功');
      deleteSpaceCb();
      onSubmit();
    } catch (error: any) {
      if (epoch.current === current)
        setFailure(error?.message || error?.msg || error?.desc || '删除未完成');
    } finally {
      if (epoch.current === current) {
        busy.current = false;
        setSubmitting(false);
      }
    }
  };

  const handleClose = () => {
    onClose();
  };

  const buttons: ButtonConfig[] = [
    {
      key: 'cancel',
      text: '取消',
      type: 'default',
      onClick: () => handleClose(),
    },
    {
      key: 'submit',
      text: '确认',
      type: 'primary',
      onClick: () => handleSubmit(),
      disabled:
        !read ||
        !sent ||
        !/^[0-9]{4,10}$/.test(verifyCode) ||
        sending ||
        submitting ||
        reading,
    },
  ];

  return (
    <Modal
      title="删除空间"
      open={open}
      onCancel={handleClose}
      footer={null}
      width={500}
      className={styles.deleteModal}
      destroyOnClose
      centered
      maskClosable={false}
      keyboard={false}
    >
      <div className={styles.modalContent}>
        <div className={styles.warningSection}>
          <div className={styles.warningIcon}>
            <img src={warningImg} alt="warning" />
          </div>
          <div className={styles.warningText}>
            删除后将无法继续访问此空间。空间仍有资源、其他成员或未停止任务时，须先完成处理。
          </div>
        </div>

        <div className={styles.formSection}>
          <div className={styles.formLabel}>
            {reading
              ? '正在核对当前空间版本…'
              : '验证码发送至当前若依账号绑定手机号'}
          </div>
          <div className={styles.codeInputSection}>
            <Input
              className={styles.codeInput}
              value={verifyCode}
              onChange={event =>
                setVerifyCode(
                  event.target.value.replace(/\D/g, '').slice(0, 10)
                )
              }
              placeholder="请输入验证码"
              autoComplete="one-time-code"
              inputMode="numeric"
              disabled={submitting}
            />
            <Button
              className={styles.sendCodeBtn}
              type="link"
              onClick={handleSend}
              disabled={!read || sending || submitting || reading}
              loading={sending}
            >
              {sent ? '重新发送验证码' : '发送验证码'}
            </Button>
          </div>
          {failure && (
            <div role="alert" style={{ color: '#cf1322', marginTop: 12 }}>
              {failure}
            </div>
          )}
        </div>
      </div>

      <div className={styles.modalFooter}>
        <ButtonGroup buttons={buttons} size="large" />
      </div>
    </Modal>
  );
};

export default DeleteSpaceModal;
