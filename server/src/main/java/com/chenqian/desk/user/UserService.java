package com.chenqian.desk.user;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenqian.desk.common.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    /** 对得上返回用户，对不上返回 null */
    public User checkPassword(String username, String password) {
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        return user != null && password != null && passwordEncoder.matches(password, user.getPasswordHash()) ? user : null;
    }

    public User create(String username, String password, String nickname, String role) {
        boolean nameOk = username != null && username.length() >= 3 && username.length() <= 20
                && username.chars().allMatch(c -> c == '_' || (c < 128 && Character.isLetterOrDigit(c)));
        if (!nameOk) {
            throw new BizException("账号要 3 到 20 位，只能用字母、数字和下划线");
        }
        if (password == null || password.length() < 6 || password.length() > 32) {
            throw new BizException("密码要 6 到 32 位");
        }
        String nick = nickname == null ? "" : nickname.trim();
        if (nick.isEmpty() || nick.length() > 12) {
            throw new BizException("昵称要 1 到 12 个字");
        }
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setNickname(nick);
        user.setRole(role);
        user.setStatus(1);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BizException("这个账号已经有人用了");
        }
        return user;
    }

    public User get(long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException("没有这个用户");
        }
        return user;
    }

    public void setStatus(long id, int status) {
        User patch = new User();
        patch.setId(id);
        patch.setStatus(status == 0 ? 0 : 1);
        userMapper.updateById(patch);
    }
}
