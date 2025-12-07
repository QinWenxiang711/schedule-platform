-- 插入管理员账户
-- 用户名: 000, 密码: 0000, 角色: ROLE_ADMIN
INSERT INTO user (username, password, nickname, role, avatar) 
SELECT '000', '0000', '系统管理员', 'ROLE_ADMIN', 'data:image/svg+xml,%3Csvg xmlns=''http://www.w3.org/2000/svg'' width=''100'' height=''100''%3E%3Ccircle cx=''50'' cy=''50'' r=''50'' fill=''%23667eea''/%3E%3Ctext x=''50'' y=''60'' font-size=''40'' text-anchor=''middle'' fill=''white'' font-weight=''bold''%3E管%3C/text%3E%3C/svg%3E'
WHERE NOT EXISTS (SELECT 1 FROM user WHERE username = '000');
