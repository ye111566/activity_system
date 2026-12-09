//公共方法,每个页面都引这个文件
var currentUser = null;

async function request(url, options) {
    var config = Object.assign({ credentials: 'same-origin', cache: 'no-store' }, options || {});
    var response;
    try {
        response = await fetch(url, config);
    } catch (e) {
        return { status: 0, body: { code: 'NETWORK', message: '网络连接失败' } };
    }
    var body = null;
    try {
        body = await response.json();
    } catch (e) {
        body = { code: 'BAD_RESPONSE', message: '服务器返回的数据格式不对' };
    }
    return { status: response.status, body: body };
}

function apiGet(url) {
    return request(url, { method: 'GET' });
}

function apiPost(url, data) {
    return request(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8' },
        body: new URLSearchParams(data || {}).toString()
    });
}

function esc(value) {
    return String(value == null ? '' : value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}

function toast(message, error) {
    var box = document.getElementById('toast');
    if (!box) {
        box = document.createElement('div');
        box.id = 'toast';
        box.className = 'toast';
        document.body.appendChild(box);
    }
    box.textContent = message;
    box.className = 'toast show' + (error ? ' error' : '');
    clearTimeout(box.timer);
    box.timer = setTimeout(function () {
        box.className = 'toast';
    }, 2500);
}

function homeFor(role) {
    if (role === 'admin') {
        return 'admin.html';
    }
    if (role === 'teacher') {
        return 'teacher.html';
    }
    return 'activities.html';
}

//进页面先查当前登录的人 角色不对就送回自己的页面
async function initPage(role) {
    var result = await apiGet('api/me');
    if (result.status === 401) {
        location.replace('index.html');
        return null;
    }
    if (result.body.code !== 'SUCCESS') {
        toast(result.body.message || '获取登录信息失败', true);
        return null;
    }
    currentUser = result.body.data;
    if (role && currentUser.role !== role) {
        location.replace(homeFor(currentUser.role));
        return null;
    }
    var nameBox = document.getElementById('userName');
    if (nameBox) {
        nameBox.textContent = currentUser.realName;
    }
    var roleLinks = document.querySelectorAll('.student-only');
    for (var i = 0; i < roleLinks.length; i++) {
        roleLinks[i].hidden = currentUser.role !== 'student';
    }
    roleLinks = document.querySelectorAll('.teacher-only');
    for (var j = 0; j < roleLinks.length; j++) {
        roleLinks[j].hidden = currentUser.role !== 'teacher';
    }
    if (currentUser.role === 'student') {
        startNotificationPolling('api/notifications/pending');
    } else if (currentUser.role === 'teacher') {
        startNotificationPolling('api/teacher/notifications/pending');
    }
    return currentUser;
}

//老师收到申请通知的时候用带按钮的弹窗 可以直接打开名单审批
function showNotification(item) {
    return new Promise(function (resolve) {
        if (currentUser && currentUser.role === 'teacher'
            && item.type === 'applied' && item.activityId) {
            showReviewDialog(item, resolve);
            return;
        }
        alert(item.content);
        resolve(false);
    });
}

function showReviewDialog(item, done) {
    var mask = document.createElement('div');
    mask.className = 'alert-mask';
    mask.innerHTML = '<div class="alert-card">' +
        '<h3>新的加入申请</h3>' +
        '<p>' + esc(item.content) + '</p>' +
        '<div class="alert-actions">' +
        '<button id="alertReviewBtn" class="btn primary" type="button">打开名单审批</button>' +
        '<button id="alertCloseBtn" class="btn" type="button">知道了</button>' +
        '</div></div>';
    document.body.appendChild(mask);

    function close(openedPage) {
        if (mask.parentNode) {
            mask.parentNode.removeChild(mask);
        }
        done(openedPage);
    }

    document.getElementById('alertReviewBtn').addEventListener('click', function () {
        var url = 'teacher.html?activityId=' + item.activityId + '&review=1';
        var win = window.open(url, '_blank');
        if (win) {
            try {
                win.focus();
            } catch (e) {
                //忽略焦点异常
            }
        } else {
            location.href = url;
            return;
        }
        close(true);
    });
    document.getElementById('alertCloseBtn').addEventListener('click', function () {
        close(false);
    });
}

//同一账号开多个标签页时 只有抢到 Web Locks 的标签页弹 alert
//弹完以后用 BroadcastChannel 通知所有标签页一起刷新
var notificationStarted = false;
var refreshChannel = null;
var refreshScheduled = false;

function setupRefreshChannel() {
    if (refreshChannel) {
        return;
    }
    if (window.BroadcastChannel) {
        refreshChannel = new BroadcastChannel('activity-refresh-' + currentUser.userId);
        refreshChannel.onmessage = function (event) {
            if (event.data && event.data.type === 'refresh') {
                reloadPageOnce();
            }
        };
        return;
    }
    window.addEventListener('storage', function (event) {
        if (event.key === 'activity-refresh-' + currentUser.userId && event.newValue) {
            reloadPageOnce();
        }
    });
}

function reloadPageOnce() {
    if (refreshScheduled) {
        return;
    }
    refreshScheduled = true;
    setTimeout(function () {
        location.reload();
    }, 200);
}

function broadcastRefresh() {
    if (refreshChannel) {
        refreshChannel.postMessage({ type: 'refresh' });
    } else {
        try {
            localStorage.setItem('activity-refresh-' + currentUser.userId,
                Date.now() + ':' + Math.random());
        } catch (e) {
            //浏览器禁用了本地存储就不广播 当前标签页自己刷新
        }
    }
}

function startNotificationPolling(pollUrl) {
    if (notificationStarted) {
        return;
    }
    notificationStarted = true;
    setupRefreshChannel();
    var loopStarted = false;
    function runLoop() {
        if (loopStarted) {
            return;
        }
        loopStarted = true;
        startNotificationLoop(pollUrl);
    }
    if (navigator.locks && navigator.locks.request) {
        navigator.locks.request('activity-alert-' + currentUser.userId,
            { mode: 'exclusive' }, function () {
                runLoop();
                return new Promise(function () {
                    //一直拿着锁 标签页关了或者刷新了才释放
                });
            }).catch(function () {
                //浏览器不支持锁的时候退回当前标签页自己轮询
                runLoop();
            });
        return;
    }
    runLoop();
}

function startNotificationLoop(pollUrl) {
    var timer = null;
    var running = false;

    async function tick() {
        if (running) {
            return;
        }
        running = true;
        var result = await apiGet(pollUrl);
        if (result.status === 401 || result.status === 403) {
            running = false;
            return;
        }
        if (result.body.code === 'SUCCESS') {
            var list = result.body.data || [];
            var openUrls = [];
            var hadAlert = false;
            for (var i = 0; i < list.length; i++) {
                var item = list[i];
                hadAlert = true;
                //先把这个标签页领到的弹窗全部弹完 再广播刷新
                await showNotification(item);
                if (item.openCheckin && item.activityId) {
                    var url = 'activity.html?id=' + item.activityId + '&checkin=1';
                    if (openUrls.indexOf(url) === -1) {
                        openUrls.push(url);
                    }
                }
            }
            for (var j = 0; j < openUrls.length; j++) {
                var win = window.open(openUrls[j], '_blank');
                if (win) {
                    try {
                        win.focus();
                    } catch (e) {
                        //有些浏览器不允许从后台标签页抢焦点 忽略
                    }
                } else if (confirm('浏览器拦截了新标签页，要直接打开签到页面吗')) {
                    location.href = openUrls[j];
                    return;
                }
            }
            //这一批弹窗全部弹完 通知所有标签页刷新 自己最后也刷新
            if (hadAlert) {
                broadcastRefresh();
                reloadPageOnce();
                return;
            }
        }
        running = false;
        clearTimeout(timer);
        timer = setTimeout(tick, 5000);
    }

    document.addEventListener('visibilitychange', function () {
        if (!document.hidden) {
            tick();
        }
    });
    setTimeout(tick, 800);
}

function markNav(name) {
    var link = document.querySelector('.nav a[data-nav="' + name + '"]');
    if (link) {
        link.classList.add('active');
    }
}

function bindLogout() {
    var btn = document.getElementById('logoutBtn');
    if (!btn) {
        return;
    }
    btn.addEventListener('click', async function () {
        await apiPost('api/logout');
        location.replace('index.html');
    });
}

//学生和老师改自己的昵称
function bindNickname() {
    var btn = document.getElementById('nicknameBtn');
    if (!btn) {
        return;
    }
    btn.addEventListener('click', async function () {
        if (!currentUser) {
            return;
        }
        var name = prompt('请输入新的昵称', currentUser.realName || '');
        if (name == null) {
            return;
        }
        name = name.trim();
        if (!name) {
            toast('昵称不能为空', true);
            return;
        }
        var result = await apiPost('api/profile', { realName: name });
        if (result.body.code === 'SUCCESS') {
            currentUser.realName = result.body.data.realName;
            var nameBox = document.getElementById('userName');
            if (nameBox) {
                nameBox.textContent = currentUser.realName;
            }
            toast('昵称已修改');
        } else {
            toast(result.body.message || '修改失败', true);
        }
    });
}

function formatTime(text) {
    return text ? String(text).replace('T', ' ') : '-';
}

//后台返回的时间中间是空格,直接newDate有些浏览器不认
function parseTime(text) {
    return text ? new Date(String(text).replace(' ', 'T')) : null;
}

//转成datetime-local能用的格式
function toInputTime(text) {
    return text ? String(text).replace(' ', 'T') : '';
}

function statusClass(text) {
    if (text === '报名中' || text === '已报名' || text === '已签到' || text === '签到中'
        || text === '进行中' || text === '申请中') {
        return 'badge open';
    }
    if (text === '名额已满') {
        return 'badge full';
    }
    if (text === '缺勤' || text === '已取消报名' || text === '申请被拒绝') {
        return 'badge cancel';
    }
    return 'badge';
}

function phaseText(phase) {
    if (phase === 'signup') {
        return '报名中';
    }
    if (phase === 'ongoing') {
        return '进行中';
    }
    return '已结束';
}

function activityState(a) {
    if (a.myCheckinStatus === 'present') {
        return '已签到';
    }
    if (a.myCheckinStatus === 'absent') {
        return '缺勤';
    }
    if (a.phase === 'ended') {
        return '已结束';
    }
    if (a.phase === 'ongoing') {
        return a.checkinOpen && a.myStatus === 'signed' ? '签到中' : '进行中';
    }
    if (a.myStatus === 'pending') {
        return '申请中';
    }
    if (a.myStatus === 'signed') {
        return '已报名';
    }
    if (a.myStatus === 'rejected') {
        return '申请被拒绝';
    }
    if (a.signupCount >= a.capacity) {
        return '名额已满';
    }
    return '报名中';
}

//表格里的签到状态
function checkinText(item) {
    if (item.checkinStatus === 'present') {
        return '已签到';
    }
    if (item.checkinStatus === 'absent') {
        return '缺勤';
    }
    return '未签到';
}

document.addEventListener('DOMContentLoaded', function () {
    bindLogout();
    bindNickname();
    markNav(document.body.getAttribute('data-nav') || '');
});
