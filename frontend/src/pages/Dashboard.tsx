import { useEffect, useState } from 'react'
import { Card, Row, Col, Statistic } from 'antd'
import ReactECharts from 'echarts-for-react'
import api from '../services/api'

const Dashboard = () => {
  const [stats, setStats] = useState<any>({})

  useEffect(() => {
    api.get('/analysis/stats').then(res => {
      setStats(res.data.data || {})
    })
  }, [])

  const barOption = {
    title: { text: '分析状态分布' },
    tooltip: {},
    xAxis: { type: 'category', data: ['已完成', '处理中', '失败'] },
    yAxis: { type: 'value' },
    series: [{
      type: 'bar',
      data: [stats.completedAnalyses || 0, stats.pendingAnalyses || 0, 0]
    }]
  }

  const pieOption = {
    title: { text: '完成率', left: 'center' },
    tooltip: { trigger: 'item' },
    series: [{
      type: 'pie',
      radius: '60%',
      data: [
        { value: stats.completedAnalyses || 0, name: '已完成' },
        { value: stats.pendingAnalyses || 0, name: '未完成' }
      ]
    }]
  }

  return (
    <div>
      <h2 style={{ marginBottom: 24 }}>仪表盘</h2>
      
      <Row gutter={16}>
        <Col span={8}>
          <Card>
            <Statistic title="总分析次数" value={stats.totalAnalyses || 0} />
          </Card>
        </Col>
        <Col span={8}>
          <Card>
            <Statistic title="已完成" value={stats.completedAnalyses || 0} valueStyle={{ color: '#3f8600' }} />
          </Card>
        </Col>
        <Col span={8}>
          <Card>
            <Statistic title="处理中" value={stats.pendingAnalyses || 0} valueStyle={{ color: '#1890ff' }} />
          </Card>
        </Col>
      </Row>

      <Row gutter={16} style={{ marginTop: 24 }}>
        <Col span={12}>
          <Card>
            <ReactECharts option={barOption} style={{ height: 350 }} />
          </Card>
        </Col>
        <Col span={12}>
          <Card>
            <ReactECharts option={pieOption} style={{ height: 350 }} />
          </Card>
        </Col>
      </Row>
    </div>
  )
}

export default Dashboard
