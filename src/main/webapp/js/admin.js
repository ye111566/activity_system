(function () {
    var userForm = document.getElementById('userForm');
    var userFormTitle = document.getElementById('userFormTitle');
    var uUserId = document.getElementById('uUserId');
    var uPassword = document.getElementById('uPassword');
    var uRole = document.getElementById('uRole');
    var uRealName = document.getElementById('uRealName');
    var userSubmitBtn = document.getElementById('userSubmitBtn');
    var cancelUserEditBtn = document.getElementById('cancelUserEditBtn');
    var userRows = document.getElementById('userRows');

    var activityRows = document.getElementById('activityRows');
    var attendeePanel = document.getElementById('attendeePanel');
    var attendeeTitle = document.getElementById('attendeeTitle');
    var attendeeRows = document.getElementById('attendeeRows');

    var editingUser = null;
    var activities = [];
    var attendeeActivityId = 0;

    function roleText(role) {
        if (role === 'teacher') {
            return '老师';
        }
        if (role === 'admin') {
            return '管理员';
        }
        return '学生';
    }

    function renderUsers(list) {
        if (list.length === 0) {
            userRows.innerHTML = '<tr><td colspan="5">还没有学生或者老师账号</td></tr>';
            return;
        }
        userRows.innerHTML = list.map(function (u) {
            return '<tr>' +
                '<td>' + esc(u.userId) + '</td>' +
                '<td>' + esc(u.realName) + '</td>' +
                '<td>' + roleText(u.role) + '</td>' +
                '<td>' + formatTime(u.createTime) + '</td>' +
                '<td><div class="list-actions">' +
                '<button class="btn small" data-act="edit-user" data-user="' + esc(u.userId) + '">修改</button>' +
                '<button class="btn small danger" data-act="delete-user" data-user="' + esc(u.userId) + '">删除</button>' +
                '</div></td>' +
                '</tr>';
        }).join('');
    }

    async function loadUsers() {
        var result = await apiGet('api/admin/users');
        if (result.status === 401 || result.status === 403) {
            location.replace('index.html');
            return;
        }
        if (result.body.code !== 'SUCCESS') {
            toast(result.body.message || '加载账号失败', true);
            return;
        }
        renderUsers(result.body.data || []);
    }

    function resetUserForm() {
        editingUser = null;
        userForm.reset();
        uUserId.disabled = false;
        uRole.disabled = false;
        uPassword.placeholder = '4到32位';
        userFormTitle.textContent = '新建账号';
        userSubmitBtn.textContent = '创建账号';
        cancelUserEditBtn.hidden = true;
    }

    function editUser(userId) {
        var found = null;
        apiGet('api/admin/users').then(function (result) {
            if (result.body.code !== 'SUCCESS') {
                return;
            }
            (result.body.data || []).forEach(function (u) {
                if (u.userId === userId) {
                    found = u;
                }
            });
            if (!found) {
                return;
            }
            editingUser = found.userId;
            uUserId.value = found.userId;
            uUserId.disabled = true;
            uPassword.value = '';
            uPassword.placeholder = '留空就不修改密码';
            uRole.value = found.role;
            uRole.disabled = true;
            uRealName.value = found.realName;
            userFormTitle.textContent = '修改账号 ' + found.userId;
            userSubmitBtn.textContent = '保存修改';
            cancelUserEditBtn.hidden = false;
            document.getElementById('users').scrollIntoView({ behavior: 'smooth' });
        });
    }

    async function deleteUser(userId) {
        if (!confirm('确定删除账号 ' + userId + ' 吗 老师删除以后他的活动和报名记录也会一起删掉')) {
            return;
        }
        var result = await apiPost('api/admin/users', { action: 'delete', userId: userId });
        if (result.body.code === 'SUCCESS') {
            toast('账号已删除');
            loadUsers();
            loadActivities();
        } else {
            toast(result.body.message || '删除失败', true);
        }
    }

    userForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        var data = {
            action: editingUser ? 'update' : 'create',
            userId: uUserId.value.trim(),
            password: uPassword.value,
            role: uRole.value,
            realName: uRealName.value.trim()
        };
        if (!data.userId) {
            toast('账号不能为空', true);
            return;
        }
        if (!editingUser && (!data.password || !data.role)) {
            toast('新建账号要填密码和类型', true);
            return;
        }
        userSubmitBtn.disabled = true;
        var result = await apiPost('api/admin/users', data);
        userSubmitBtn.disabled = false;
        if (result.body.code === 'SUCCESS') {
            toast(result.body.message);
            resetUserForm();
            loadUsers();
        } else {
            toast(result.body.message || '保存失败', true);
        }
    });

    userRows.addEventListener('click', function (event) {
        var btn = event.target.closest('button[data-act]');
        if (!btn) {
            return;
        }
        var userId = btn.getAttribute('data-user');
        if (btn.getAttribute('data-act') === 'edit-user') {
            editUser(userId);
        } else {
            deleteUser(userId);
        }
    });

    function renderActivities() {
        if (activities.length === 0) {
            activityRows.innerHTML = '<tr><td colspan="6">还没有活动</td></tr>';
            return;
        }
        activityRows.innerHTML = activities.map(function (a) {
            return '<tr>' +
                '<td>' + a.id + '</td>' +
                '<td class="wrap">' + esc(a.title) + '</td>' +
                '<td>' + esc(a.teacherName || '-') + '</td>' +
                '<td>' + formatTime(a.startTime) + ' 到 ' + formatTime(a.endTime) + '</td>' +
                '<td>' + a.signupCount + ' / ' + a.presentCount + '</td>' +
                '<td><div class="list-actions">' +
                '<button class="btn small" data-act="attendees" data-id="' + a.id + '">名单</button>' +
                '<button class="btn small danger" data-act="delete-activity" data-id="' + a.id + '">删除</button>' +
                '</div></td>' +
                '</tr>';
        }).join('');
    }

    async function loadActivities() {
        var result = await apiGet('api/admin/activities');
        if (result.status === 401 || result.status === 403) {
            location.replace('index.html');
            return;
        }
        if (result.body.code !== 'SUCCESS') {
            toast(result.body.message || '加载活动失败', true);
            return;
        }
        activities = result.body.data || [];
        renderActivities();
    }

    function findActivity(id) {
        return activities.filter(function (a) {
            return a.id === id;
        })[0];
    }

    async function openAttendees(a) {
        attendeeActivityId = a.id;
        attendeePanel.hidden = false;
        attendeeTitle.textContent = a.title + ' 的报名名单';
        await loadAttendees();
        attendeePanel.scrollIntoView({ behavior: 'smooth' });
    }

    async function loadAttendees() {
        var result = await apiGet('api/admin/signups?activityId=' + attendeeActivityId);
        if (result.body.code !== 'SUCCESS') {
            attendeeRows.innerHTML = '<tr><td colspan="7">' + esc(result.body.message || '加载失败') + '</td></tr>';
            return;
        }
        renderAttendees(result.body.data || []);
    }

    function renderAttendees(list) {
        if (list.length === 0) {
            attendeeRows.innerHTML = '<tr><td colspan="7">还没有人报名</td></tr>';
            return;
        }
        attendeeRows.innerHTML = list.map(function (s) {
            var checkin = checkinText(s);
            var signupStatus = s.status === 'pending' ? '申请中'
                : (s.status === 'rejected' ? '已拒绝'
                    : (s.status === 'signed' ? '已报名' : '已取消'));
            var type = s.checkinType === 'code' ? '口令签到'
                : (s.checkinType === 'teacher' ? '老师修改'
                    : (s.checkinType === 'system' ? '系统标记'
                        : (s.checkinType === 'admin' ? '管理员修改' : '-')));
            var buttons = '';
            if (s.status === 'signed') {
                buttons = '<button class="btn small" data-act="set" data-user="' + esc(s.userId)
                    + '" data-status="present">设为签到</button>' +
                    '<button class="btn small danger" data-act="set" data-user="' + esc(s.userId)
                    + '" data-status="absent">设为缺勤</button>';
            }
            return '<tr>' +
                '<td>' + esc(s.realName) + '</td>' +
                '<td>' + esc(s.userId) + '</td>' +
                '<td>' + signupStatus + '</td>' +
                '<td><span class="' + statusClass(checkin) + '">' + checkin + '</span></td>' +
                '<td>' + formatTime(s.checkinTime) + '</td>' +
                '<td>' + type + '</td>' +
                '<td><div class="list-actions">' + buttons + '</div></td>' +
                '</tr>';
        }).join('');
    }

    activityRows.addEventListener('click', function (event) {
        var btn = event.target.closest('button[data-act]');
        if (!btn) {
            return;
        }
        var id = Number(btn.getAttribute('data-id'));
        var a = findActivity(id);
        if (!a) {
            return;
        }
        if (btn.getAttribute('data-act') === 'attendees') {
            openAttendees(a);
        } else {
            deleteActivity(a);
        }
    });

    async function deleteActivity(a) {
        if (!confirm('确定删除活动「' + a.title + '」吗 报名和签到记录也会一起删掉')) {
            return;
        }
        var result = await apiPost('api/admin/activities', { action: 'delete', id: a.id });
        if (result.body.code === 'SUCCESS') {
            toast('活动已删除');
            if (attendeeActivityId === a.id) {
                attendeePanel.hidden = true;
            }
            loadActivities();
        } else {
            toast(result.body.message || '删除失败', true);
        }
    }

    attendeeRows.addEventListener('click', async function (event) {
        var btn = event.target.closest('button[data-act="set"]');
        if (!btn) {
            return;
        }
        btn.disabled = true;
        var result = await apiPost('api/admin/signups', {
            activityId: attendeeActivityId,
            userId: btn.getAttribute('data-user'),
            status: btn.getAttribute('data-status')
        });
        if (result.body.code === 'SUCCESS') {
            toast('签到状态已修改');
            loadAttendees();
            loadActivities();
        } else {
            toast(result.body.message || '修改失败', true);
            btn.disabled = false;
        }
    });

    cancelUserEditBtn.addEventListener('click', resetUserForm);
    document.getElementById('refreshBtn').addEventListener('click', function () {
        loadUsers();
        loadActivities();
    });
    document.getElementById('closeAttendeeBtn').addEventListener('click', function () {
        attendeePanel.hidden = true;
    });

    initPage('admin').then(function (user) {
        if (user) {
            loadUsers();
            loadActivities();
        }
    });
})();
