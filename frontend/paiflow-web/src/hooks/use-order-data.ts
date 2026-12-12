import useUserStore from '@/store/user-store';
import { useEffect } from 'react';
import useOrderStore from '@/store/spark-store/order-store';
import {
  getOrderList,
  getResourceUsage,
  getUserMeta,
  getTeamMeta,
  getSpecialUser,
} from '@/services/order';
import useSpaceStore from '@/store/space-store';

/** ## 用户订单数据 hooks
 * @description 根据订单状态、有效期(暂无)筛选出用户当前套餐
 * @description 根据 trace日志 expireTime 确定traceLog页可筛选范围
 */
export default function useOrderData() {
  const {
    setUserOrderList,
    setUserOrderType,
    setUserOrderNow,
    setTraceColumn,
    setUserOrderMeta,
    setSpaceTypeAtom,
    setIsSpecialUser,
  } = useOrderStore();

  const spaceType = useSpaceStore(state => state.spaceType);
  const spaceId = useSpaceStore(state => state.spaceId);
  const identity = useUserStore(state => state.user?.uid);
  const scope = (): string => {
    const current = useSpaceStore.getState();
    return JSON.stringify([
      localStorage.getItem('accessToken'),
      current.spaceType,
      current.enterpriseId,
      current.spaceId,
    ]);
  };
  useEffect(() => {
    setUserOrderList([]);
    setUserOrderType('unknown');
    setUserOrderNow({});
    setTraceColumn([]);
    setUserOrderMeta([]);
    setIsSpecialUser(false);
  }, [spaceType, spaceId, identity]);

  useEffect(() => {
    setSpaceTypeAtom(spaceType);
  }, [spaceType, setSpaceTypeAtom]);

  /** ## 获取用户订单数据，判断用户套餐等级
   * @description 筛选出用户当前套餐等级，设置 userOrderType
   * @description 筛选出用户当前套餐，设置 userOrderNow
   */
  const fetchOrderList = async () => {
    const captured = scope();
    try {
      const params = { page: '1', pageSize: '50' };
      const res = await getOrderList(params);
      if (captured !== scope()) return;
      if (!Array.isArray(res)) throw new Error('商业订单没有已核验来源');
      setUserOrderList(res);
    } catch (error) {
      if (captured !== scope()) return;
      setUserOrderList([]);
      setUserOrderType('unknown');
    }
  };

  /** ## 获取当前用户套餐 -- 根据个人版还是空间版做区分 */
  const fetchUserMeta = async () => {
    const captured = scope();
    try {
      const res = await (spaceType === 'team' ? getTeamMeta() : getUserMeta());
      // console.log('🚀 ~ useOrderData.ts:115 ~ res:', res);

      if (captured !== scope()) return;
      if (
        !Array.isArray(res) ||
        res.some(
          item =>
            !item ||
            typeof item.menu !== 'string' ||
            typeof item.startTime !== 'string' ||
            typeof item.endTime !== 'string' ||
            typeof item.isExpired !== 'boolean'
        )
      )
        throw new Error('商业套餐没有已核验的原字段来源');
      setUserOrderMeta(res);
    } catch (error) {
      if (captured === scope()) setUserOrderMeta([]);
    }
  };

  /** ## 获取是否为特定用户 */
  const fetchSpecialUser = async () => {
    const captured = scope();
    try {
      const res = await getSpecialUser();
      if (captured !== scope()) return;
      if (typeof res !== 'boolean') throw new Error('特殊权益没有明确布尔回执');
      setIsSpecialUser(res);
    } catch (error) {
      if (captured === scope()) setIsSpecialUser(false);
    }
  };

  return { fetchOrderList, fetchUserMeta, fetchSpecialUser };
}
