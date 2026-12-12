import React, { useState, useMemo, useRef, useEffect, memo } from 'react';
import { cloneDeep, isEqual } from 'lodash';
import { message, Dropdown, Space, Tooltip } from 'antd';
import useFlowsManager from '@/components/workflow/store/use-flows-manager';
import SingleNodeDebugging from '@/components/workflow/drawer/single-node-debugging';
import { generateDefaultInput } from '@/components/workflow/utils/reactflowUtils';
import { useTranslation } from 'react-i18next';
import { useMemoizedFn } from 'ahooks';
import { useNodeCommon } from '@/components/workflow/hooks/use-node-common';
import { UseNodeDebuggerReturn } from '@/components/workflow/types/nodes';
import { Icons } from '@/components/workflow/icons';
import { runNodeDebug, nodeDebugSnapshot } from '@/services/node-debug';

const useNodeDebugger = (id, data, labelInput): UseNodeDebuggerReturn => {
  const { currentNode } = useNodeCommon({ id, data });
  const { t } = useTranslation();
  const setShowNodeList = useFlowsManager(state => state.setShowNodeList);
  const autoSaveCurrentFlow = useFlowsManager(
    state => state.autoSaveCurrentFlow
  );
  const currentStore = useFlowsManager(state => state.getCurrentStore());
  const currentFlow = useFlowsManager(state => state.currentFlow);
  const setSingleNodeDebuggingInfo = useFlowsManager(
    state => state.setSingleNodeDebuggingInfo
  );
  const nodes = currentStore(state => state.nodes);
  const checkNode = currentStore(state => state.checkNode);
  const setNode = currentStore(state => state.setNode);
  const [open, setOpen] = useState(false);
  const [refInputs, setRefInputs] = useState([]);

  const activeDebug = useRef<AbortController | null>(null);
  useEffect(
    () => () => {
      const controller = activeDebug.current;
      controller?.abort();
      activeDebug.current = null;
      if (
        controller &&
        useFlowsManager.getState().singleNodeDebuggingInfo?.controller ===
          controller
      ) {
        setSingleNodeDebuggingInfo({ nodeId: '', controller: null });
        setShowNodeList(true);
      }
    },
    [id, currentFlow?.flowId]
  );
  const nodeDebugExect = useMemoizedFn((currentNode, debuggerNode) => {
    if (activeDebug.current && !activeDebug.current.signal.aborted) {
      message.warning('当前节点调试仍在回读');
      return;
    }
    if (currentFlow?.revision === undefined) {
      message.warning('请先读取工作流的准确版本后调试');
      return;
    }
    const controller = new AbortController();
    activeDebug.current = controller;
    const snapshot = nodeDebugSnapshot(debuggerNode);
    const originalConfiguration = nodeDebugSnapshot(currentNode);
    const params = {
      flowId: currentFlow?.flowId,
      revision: currentFlow.revision,
      name: currentFlow?.name,
      description: currentFlow?.description,
      data: { nodes: [snapshot], edges: [] },
    };
    setShowNodeList(false);
    setNode(id, old => ({ ...old, data: { ...old.data, status: 'running' } }));
    setSingleNodeDebuggingInfo({ nodeId: id, controller });
    const owns = (): boolean =>
      activeDebug.current === controller && !controller.signal.aborted;
    runNodeDebug(id, params, controller.signal)
      .then(res => {
        if (!owns()) return;
        const live = currentStore.getState().nodes.find(node => node.id === id);
        if (!live || !isEqual(nodeDebugSnapshot(live), originalConfiguration)) {
          if (live)
            setNode(id, old => ({
              ...old,
              data: {
                ...old.data,
                status: 'failed',
                debuggerResult: {
                  failedReason: '节点配置已变化，本次结果保留在中心运行记录',
                },
              },
            }));
          message.info('节点配置已变化，本次结果保留在中心运行记录');
          return;
        }
        if (res.code === 0 && res.data) {
          const result = res.data;
          const debuggerResult = {
            timeCost: result.node_exec_cost ?? undefined,
            tokenCost: result.token_cost?.total_tokens ?? undefined,
            input: JSON.parse(result.input),
            output: JSON.parse(result.output),
            rawOutput: result.raw_output,
          };
          setNode(id, old => ({
            ...old,
            data: { ...old.data, status: 'success', debuggerResult },
          }));
        } else
          setNode(id, old => ({
            ...old,
            data: {
              ...old.data,
              status: 'failed',
              debuggerResult: { failedReason: res.message || '中心调试未成功' },
            },
          }));
      })
      .catch((error: unknown) => {
        if (activeDebug.current !== controller) return;
        const reason =
          error instanceof Error
            ? error.message
            : error && typeof error === 'object' && 'message' in error
              ? String(error.message)
              : '节点调试结果待核对';
        setNode(id, old => ({
          ...old,
          data: {
            ...old.data,
            status: 'failed',
            debuggerResult: { failedReason: reason },
          },
        }));
        message.error(reason);
      })
      .finally(() => {
        if (activeDebug.current === controller) {
          activeDebug.current = null;
          setShowNodeList(true);
          if (
            useFlowsManager.getState().singleNodeDebuggingInfo?.controller ===
            controller
          )
            setSingleNodeDebuggingInfo({ nodeId: '', controller: null });
        }
      });
  });

  const handleNodeDebug = useMemoizedFn(() => {
    if (!checkNode(id)) {
      message.warning(t('workflow.promptDebugger.nodeValidationWarning'));
      return;
    }
    const currentNode = nodes.find(node => node.id === id);
    const refInputs = currentNode.data.inputs
      .filter(input => input.schema.value.type === 'ref')
      ?.map(input => {
        return {
          id: input.id,
          name: input.name,
          required: input?.required,
          type: input?.schema?.type,
          default: input?.fileType
            ? []
            : input?.schema?.type === 'object'
              ? '{}'
              : input?.schema?.type.includes('array')
                ? '[]'
                : generateDefaultInput(input?.schema?.type),
          fileType: input.fileType,
        };
      });
    if (refInputs.length === 0) {
      const debuggerNode = cloneDeep(currentNode);
      debuggerNode.data.inputs = debuggerNode.data.inputs?.filter(
        input => input?.schema?.value?.content
      );
      nodeDebugExect(currentNode, debuggerNode);
    } else {
      setRefInputs(refInputs);
      setOpen(true);
    }
  });

  const remarkStatus = useMemo(() => {
    const data = currentNode?.data;
    if (data && Object.hasOwn(data.nodeParam, 'remark')) {
      return data.nodeParam.remarkVisible ? 'show' : 'hide';
    }
    return null;
  }, [currentNode]);

  const remarkClick = (): void => {
    setNode(id, {
      ...currentNode,
      data: {
        ...currentNode.data,
        nodeParam: {
          ...currentNode.data.nodeParam,
          remarkVisible: remarkStatus === 'show' ? false : true,
          remark: remarkStatus ? currentNode.data.nodeParam.remark : '',
        },
      },
    });
    autoSaveCurrentFlow();
  };

  const labelInputId = useMemo(() => {
    return id + labelInput;
  }, [id, labelInput]);

  return {
    open,
    setOpen,
    refInputs,
    setRefInputs,
    handleNodeDebug,
    nodeDebugExect,
    remarkStatus,
    remarkClick,
    labelInputId,
  };
};

const NodeMenu = ({ id, remarkStatus, remarkClick }): React.ReactElement => {
  const { t } = useTranslation();
  const currentStore = useFlowsManager(state => state.getCurrentStore());
  const deleteNode = currentStore(state => state.deleteNode);
  const copyNode = currentStore(state => state.copyNode);
  const setNodeInfoEditDrawerlInfo = useFlowsManager(
    state => state.setNodeInfoEditDrawerlInfo
  );
  const items = [
    {
      key: '1',
      label: (
        <Space size={4}>
          <img width={15} src={Icons.nodeOperation.remark} alt="" />
          <span className="text-[#99A1B6]">
            {remarkStatus
              ? remarkStatus === 'show'
                ? t('workflow.nodes.common.hideNote')
                : t('workflow.nodes.common.showNote')
              : t('workflow.nodes.common.addNote')}
          </span>
        </Space>
      ),
      onClick: (e): void => {
        e.domEvent.stopPropagation();
        remarkClick();
      },
    },
    {
      key: '2',
      label: (
        <Space size={4}>
          <img width={15} src={Icons.nodeOperation.copy} alt="" />
          <span className="text-[#99A1B6]">
            {t('workflow.nodes.common.createCopy')}
          </span>
        </Space>
      ),
      onClick: (e): void => {
        e.domEvent.stopPropagation();
        copyNode(id);
      },
    },
    {
      key: '3',
      label: (
        <Space size={4}>
          <div className="w-[15px] h-[15px] flex justify-center items-center delete-icon"></div>
          <span className="delete-text">
            {t('workflow.nodes.common.deleteNode')}
          </span>
        </Space>
      ),
      'data-type': 'delete',
      onClick: (e): void => {
        e.domEvent.stopPropagation();
        deleteNode(id);
        setNodeInfoEditDrawerlInfo({
          open: false,
          nodeId: '',
        });
      },
    },
  ];
  return (
    <Dropdown
      menu={{ items }}
      placement="bottomLeft"
      overlayClassName="dropdown"
    >
      <img
        src={Icons.nodeOperation.dot}
        className="w-4 h-4 cursor-pointer hover:bg-[#DDE3F1] rounded-[2px]"
        alt=""
      />
    </Dropdown>
  );
};

function index({ data, id, labelInput = 'labelInput' }): React.ReactElement {
  const {
    open,
    setOpen,
    refInputs,
    setRefInputs,
    nodeDebugExect,
    handleNodeDebug,
    remarkStatus,
    remarkClick,
    labelInputId,
  } = useNodeDebugger(id, data, labelInput);
  const { nodeType } = useNodeCommon({ id, data });
  const getCurrentStore = useFlowsManager(state => state.getCurrentStore);
  const currentStore = getCurrentStore();
  const updateNodeNameStatus = currentStore(
    state => state.updateNodeNameStatus
  );
  const canvasesDisabled = useFlowsManager(state => state.canvasesDisabled);

  return (
    <>
      {!canvasesDisabled ? (
        <div className="flex items-center gap-3">
          <SingleNodeDebugging
            id={id}
            open={open}
            setOpen={setOpen}
            refInputs={refInputs}
            setRefInputs={setRefInputs}
            nodeDebugExect={nodeDebugExect}
          />
          {!['if-else', 'message', 'iteration', 'question-answer'].includes(
            nodeType as string
          ) && (
            <Tooltip title="测试该节点" overlayClassName="black-tooltip">
              <img
                src={Icons.nodeOperation.nodeDebugger}
                className="w-5 h-5 cursor-pointer"
                alt=""
                onClick={() => {
                  handleNodeDebug();
                }}
                style={{
                  pointerEvents: 'auto',
                }}
              />
            </Tooltip>
          )}
          {!data?.labelEdit && (
            <Tooltip title="重命名" overlayClassName="black-tooltip">
              <img
                src={Icons.nodeOperation.nodeEdit}
                className="w-5 h-5 cursor-pointer"
                alt=""
                onClick={(e): void => {
                  e.stopPropagation();
                  updateNodeNameStatus(id, labelInputId);
                }}
              />
            </Tooltip>
          )}
          <div onClick={(e): void => e?.stopPropagation()}>
            <NodeMenu
              id={id}
              remarkStatus={remarkStatus}
              remarkClick={remarkClick}
            />
          </div>
        </div>
      ) : null}
    </>
  );
}

export default memo(index);
