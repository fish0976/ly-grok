import { useState } from 'react'
import { Upload, Button, Form, Input, Select, message, List, Tag } from 'antd'
import { InboxOutlined, DeleteOutlined } from '@ant-design/icons'
import api from '../services/api'
import { useNavigate } from 'react-router-dom'

const { Dragger } = Upload

const UploadAnalysis = () => {
  const [loading, setLoading] = useState(false)
  const [fileList, setFileList] = useState<any[]>([])
  const navigate = useNavigate()
  const [form] = Form.useForm()

  const onFinish = async (values: any) => {
    if (fileList.length === 0) {
      message.error('请至少上传一张影像文件')
      return
    }

    const formData = new FormData()
    fileList.forEach((fileItem) => {
      formData.append('files', fileItem)
    })
    formData.append('patientId', values.patientId)
    formData.append('imageType', values.imageType)

    setLoading(true)
    try {
      const res = await api.post('/analysis/upload', formData)
      message.success('上传成功，AI 正在后台分析中...')
      navigate(`/records/${res.data.data.id}`)
    } catch (err: any) {
      message.error(err.response?.data?.message || '上传失败')
    } finally {
      setLoading(false)
    }
  }

  const handleFileChange = (info: any) => {
    const newFiles = info.fileList.map((f: any) => f.originFileObj).filter(Boolean)
    setFileList(newFiles)
  }

  const normFile = (e: any) => {
    if (Array.isArray(e)) return e
    return e?.fileList?.[0]?.originFileObj
  }

  return (
    <div>
      <h2>上传影像进行 AI 分析</h2>
      <Form form={form} onFinish={onFinish} layout="vertical" style={{ maxWidth: 600 }}>
        <Form.Item name="patientId" label="患者编号" rules={[{ required: true }]}>
          <Input placeholder="例如：P20240901" />
        </Form.Item>

        <Form.Item name="imageType" label="影像类型" initialValue="CT">
          <Select>
            <Select.Option value="CT">CT</Select.Option>
            <Select.Option value="MRI">MRI</Select.Option>
            <Select.Option value="PATHOLOGY">病理切片</Select.Option>
          </Select>
        </Form.Item>

        <Form.Item label="影像文件（支持多张）">
          <Dragger 
            beforeUpload={() => false} 
            multiple
            accept=".jpg,.jpeg,.png,.dcm"
            onChange={handleFileChange}
            fileList={[]}
          >
            <p className="ant-upload-drag-icon">
              <InboxOutlined />
            </p>
            <p>点击或拖拽文件到此区域上传（可多选）</p>
            <p style={{ color: '#999' }}>支持 JPG/PNG（每张 ≤ 20MB）</p>
          </Dragger>
        </Form.Item>

        {fileList.length > 0 && (
          <div style={{ marginBottom: 16 }}>
            <div style={{ marginBottom: 8 }}>已选择文件：</div>
            <List
              size="small"
              bordered
              dataSource={fileList}
              renderItem={(file: any, index) => (
                <List.Item
                  actions={[
                    <Button 
                      key="delete" 
                      type="text" 
                      danger 
                      icon={<DeleteOutlined />} 
                      onClick={() => {
                        const newList = [...fileList]
                        newList.splice(index, 1)
                        setFileList(newList)
                      }}
                    />
                  ]}
                >
                  <Tag color="blue">{file.name}</Tag>
                  <span style={{ color: '#888', marginLeft: 8 }}>
                    {(file.size / 1024 / 1024).toFixed(2)} MB
                  </span>
                </List.Item>
              )}
            />
          </div>
        )}

        <Form.Item>
          <Button type="primary" htmlType="submit" loading={loading} block>
            开始 AI 分析
          </Button>
        </Form.Item>
      </Form>
    </div>
  )
}

export default UploadAnalysis
