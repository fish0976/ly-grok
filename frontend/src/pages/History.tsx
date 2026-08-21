import { useEffect, useState } from 'react'
import { Table, Button, Tag } from 'antd'
import { useNavigate } from 'react-router-dom'
import api from '../services/api'

const History = () => {
  const [data, setData] = useState<any[]>([])
  const [loading, setLoading] = useState(false)
  const navigate = useNavigate()

  const fetchData = async () => {
    setLoading(true)
    try {
      const res = await api.get('/analysis/records')
      setData(res.data.data || [])
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    fetchData()
  }, [])

  const columns = [
    { title: '患者编号', dataIndex: 'patientId' },
    { title: '影像类型', dataIndex: 'imageType' },
    { title: '状态', dataIndex: 'status', render: (s: string) => <Tag color={s === 'COMPLETED' ? 'green' : 'blue'}>{s}</Tag> },
    { title: '上传时间', dataIndex: 'createdAt' },
    {
      title: '操作',
      render: (_: any, record: any) => (
        <Button type="link" onClick={() => navigate(`/records/${record.id}`)}>查看详情</Button>
      )
    }
  ]

  return (
    <div>
      <h2>分析历史</h2>
      <Table 
        columns={columns} 
        dataSource={data} 
        rowKey="id" 
        loading={loading}
      />
    </div>
  )
}

export default History
