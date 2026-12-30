# 迅答：客服工作台和管理后台

客服和管理员用的网页，两种身份进同一个地址，登录后看到的不一样：

- 客服：接工单、回顾客、处理退款、把解决办法教给 AI。
- 管理员：上面这些都能看，另外管知识库、看答得准不准、看花了多少钱、改转人工规则、建客服账号、切换四个亮点的三版做法。

## 跑起来

需要 Node.js 20 或更新的版本，先把后端启动好。

```bash
npm install
npm run dev
```

浏览器打开 <http://localhost:5173>，用客服或管理员账号登录。

想在一个浏览器里同时登两个人（比如演示两个客服抢一张工单），在地址后面加 `?u=` 和随便一个名字：一个标签页开 <http://localhost:5173/?u=a>，另一个开 <http://localhost:5173/?u=b>，两边各登各的。

端口和后端地址要改的话，把 `.env.example` 复制成 `.env.local` 再改：

| 名字 | 默认值 | 说明 |
|---|---|---|
| `VITE_PORT` | `5173` | 这个网页跑在哪个端口 |
| `VITE_API` | `http://localhost:8080` | 后端地址。`/api` 开头的请求由 vite 转过去，长连接 `/ws` 由浏览器直接连它 |

打包：`npm run build`，先查一遍类型再打包，结果在 `dist` 里。长连接的地址在打包时就写死了，放到服务器上要先把 `VITE_API` 改成浏览器能访问到的后端地址；`/api` 要在 nginx 里转给后端。

## 代码在哪

```
src/
  api/          和后端打交道。types.ts 是数据长什么样，agent.ts 是客服的接口，admin.ts 是管理员的接口
  live/         长连接：client.ts 管连接、心跳、断线重连，events.ts 是会收到哪些消息
  stores/       几个页面共用的数据。session 登录信息，desk 工作台左栏，app 店名和版本，evals 跑过的评测
  composables/  几个页面共用的做法：取数据、翻页列表、定时刷新、点按钮改数据、来新工单时提醒
  router/       有哪些页面，nav.ts 是最左边那条菜单
  layouts/      最左边菜单条的外框
  views/        每个页面一个文件夹。desk/ 是客服工作台
  components/   页面里用到的小块。chat/ 是对话，ticket/ 是工单
  charts/       图表
  styles/       颜色字体在 tokens.scss，Element Plus 的样子在 element.scss
  utils/        时间金额怎么写、提示音、标题闪烁、代号翻成中文
```

想先看懂一个页面，从 `views/users/UsersView.vue` 开始，它最简单。工作台从 `views/desk/DeskView.vue` 往里看：`useWorkspace.ts` 管数据，`QueuePanel.vue`、`ReplyBox.vue`、`ContextPanel.vue` 是左中右三栏里的主要部分。

## 常见报错

- `npm install` 出现 `EBADENGINE` 警告：有几个依赖建议用更新的 Node，只是提醒，能正常装完就不用管。
- 页面提示“后端没有回应”：后端没启动，或者 `VITE_API` 写错了。改完 `.env.local` 要重新 `npm run dev`。
- `Port 5173 is already in use`：端口被别的程序占了，改一下 `VITE_PORT`。
- 提示“这是顾客账号”：顾客用的是另一个应用，这里要用客服或管理员账号。
- 顶上一直写着“和服务器断开了”：接口能通但长连接不通，检查 `VITE_API` 是不是浏览器能直接访问的地址。
- 来了工单没有声音：浏览器规定，人没点过页面之前不许出声，在页面上随便点一下就好；也看看左下角的铃铛是不是关着。
