/**
 * 用于处理后端返回的通用处理状态（如 PENDING, PROCESSING, COMPLETED, FAILED）的 Composable。
 */
export function useProcessingStatus() {
  
  /**
   * 判断状态是否为正在处理中。
   * @param {string} status - 状态字符串 ('PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED')
   * @returns {boolean}
   */
  const isProcessing = (status) => status === 'PENDING' || status === 'PROCESSING';

  /**
   * 获取状态对应的中文文本。
   * @param {string} status - 状态字符串
   * @returns {string}
   */
  const getStatusText = (status) => {
    const statusMap = {
      PENDING: '待处理',
      PROCESSING: '处理中',
      COMPLETED: '已完成',
      FAILED: '处理失败'
    };
    return statusMap[status] || '未知状态';
  };

  /**
   * 获取状态对应的 Element Plus 标签类型（颜色）。
   * @param {string} status - 状态字符串
   * @returns {string} 'info' | 'primary' | 'success' | 'danger'
   */
  const getStatusTag = (status) => {
    const tagMap = {
      PENDING: 'info',
      PROCESSING: 'primary',
      COMPLETED: 'success',
      FAILED: 'danger'
    };
    return tagMap[status] || 'info';
  };

  // 返回这些函数，以便在组件中使用
  return {
    isProcessing,
    getStatusText,
    getStatusTag,
  };
}