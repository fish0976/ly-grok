import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { Card, Descriptions, Spin, Button, Tag, Image, message, Divider } from 'antd'
import api from '../services/api'

const RecordDetail = () => {
  const { id } = useParams()
  const [record, setRecord] = useState<any>(null)
  const [imageUrls, setImageUrls] = useState<string[]>([])
  const [loading, setLoading] = useState(true)

  const fetchRecord = async () => {
    try {
      const res = await api.get(`/analysis/records/${id}`)
      setRecord(res.data.data)
    } catch (err) {
      message.error('获取记录失败')
    } finally {
      setLoading(false)
    }
  }

  const fetchImages = async () => {
    try {
      const res = await api.get(`/analysis/records/${id}/images`)
      setImageUrls(res.data.data || [])
    } catch (err) {
      // 图片获取失败不阻塞页面
    }
  }

  useEffect(() => {
    fetchRecord()
    fetchImages()

    const interval = setInterval(() => {
      if (record && !['COMPLETED', 'FAILED'].includes(record.status)) {
        fetchRecord()
      }
    }, 5000)

    return () => clearInterval(interval)
  }, [id])

  if (loading) return <Spin size="large" />

  const isProcessing = record?.status === 'PROCESSING' || record?.status === 'PENDING'

  return (
    <div>
      <h2>分析详情</h2>
      
      <Card style={{ marginBottom: 16 }}>
        <div style={{ marginBottom: 16 }}>
          <Tag color={record?.status === 'COMPLETED' ? 'green' : record?.status === 'FAILED' ? 'red' : 'blue'}>
            {record?.status}
          </Tag>
          {isProcessing && <span style={{ marginLeft: 8, color: '#1890ff' }}>正在分析中，每5秒自动刷新...</span>}
        </div>

        <Descriptions bordered column={2}>
          <Descriptions.Item label="患者编号">{record?.patientId}</Descriptions.Item>
          <Descriptions.Item label="影像类型">{record?.imageType}</Descriptions.Item>
          <Descriptions.Item label="肿瘤位置">{record?.tumorLocation || '-'}</Descriptions.Item>
          <Descriptions.Item label="肿瘤大小">{record?.tumorSize || '-'}</Descriptions.Item>
          <Descriptions.Item label="恶性概率" span={2}>
            {record?.malignancyProbability ? (record.malignancyProbability * 100).toFixed(1) + '%' : '-'}
          </Descriptions.Item>
          <Descriptions.Item label="形态描述" span={2}>{record?.morphology || '-'}</Descriptions.Item>
          <Descriptions.Item label="AI 建议" span={2}>{record?.suggestion || '-'}</Descriptions.Item>
        </Descriptions>
      </Card>

      {record?.status === 'FAILED' && (
        <Card style={{ marginBottom: 16 }}>
          <div style={{ color: 'red' }}>分析失败原因：{record.errorMessage}</div>
        </Card>
      )}

      {/* 原始影像预览 */}
      {imageUrls.length > 0 && (
        <Card title="原始影像" style={{ marginTop: 16 }}>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 16 }}>
            {imageUrls.map((url, index) => (
              <div key={index} style={{ border: '1px solid #f0f0f0', padding: 8 }}>
                <Image
                  width={280}
                  src={url}
                  alt={`原始影像 ${index + 1}`}
                  style={{ objectFit: 'contain' }}
                />
                <div style={{ textAlign: 'center', marginTop: 4, fontSize: 12, color: '#666' }}>
                  影像 {index + 1}
                </div>
              </div>
            ))}
          </div>
          <div style={{ marginTop: 8, color: '#999', fontSize: 12 }}>
            图片链接1小时内有效
          </div>
        </Card>
      )}
    </div>
  )
}

export default RecordDetail
