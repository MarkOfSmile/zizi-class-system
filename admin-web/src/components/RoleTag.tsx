import { Tag } from 'antd';

interface RoleTagProps {
  admin: boolean;
  teacher: boolean;
}

export function RoleTag({ admin, teacher }: RoleTagProps) {
  return (
    <>
      {admin ? <Tag color="red">管理员</Tag> : null}
      {teacher ? <Tag color="blue">老师</Tag> : null}
      {!admin && !teacher ? <Tag>学生</Tag> : null}
    </>
  );
}
