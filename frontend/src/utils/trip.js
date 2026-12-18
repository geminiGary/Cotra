export function validateTripId(value) {
  if (!value) return '请输入旅行编号'
  if (!/^[1-9]\d*$/.test(value)) return '编号须为正整数'
  if (value.length > 19 || BigInt(value) > 9223372036854775807n) return '编号超出范围'
  return ''
}
