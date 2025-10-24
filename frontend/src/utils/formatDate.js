/**
 * 将 ISO 格式的时间字符串格式化为用户友好的相对时间
 * @param {string} timeString - 例如 "2024-07-17T14:30:00"
 * @returns {string} - 例如 "今天 14:30", "昨天 09:15", "07-15"
 */
export function formatRelativeTime(timeString) {
  if (!timeString) return '';

  const messageDate = new Date(timeString);
  const now = new Date();
  
  const messageYear = messageDate.getFullYear();
  const messageMonth = messageDate.getMonth();
  const messageDay = messageDate.getDate();

  const nowYear = now.getFullYear();
  const nowMonth = now.getMonth();
  const nowDay = now.getDate();

  // 提取小时和分钟，并补零
  const hours = String(messageDate.getHours()).padStart(2, '0');
  const minutes = String(messageDate.getMinutes()).padStart(2, '0');
  const timePart = `${hours}:${minutes}`;

  // 判断是否是今天
  if (messageYear === nowYear && messageMonth === nowMonth && messageDay === nowDay) {
    return `今天 ${timePart}`;
  }

  // 判断是否是昨天
  const yesterday = new Date(now);
  yesterday.setDate(now.getDate() - 1);
  if (
    messageYear === yesterday.getFullYear() &&
    messageMonth === yesterday.getMonth() &&
    messageDay === yesterday.getDate()
  ) {
    return `昨天 ${timePart}`;
  }
  
  // 判断是否是同一年
  if (messageYear === nowYear) {
    const month = String(messageMonth + 1).padStart(2, '0');
    const day = String(messageDay).padStart(2, '0');
    return `${month}-${day}`;
  }

  // 如果是更早的年份
  const year = String(messageYear).slice(-2);
  const month = String(messageMonth + 1).padStart(2, '0');
  const day = String(messageDay).padStart(2, '0');
  return `${year}-${month}-${day}`;
}