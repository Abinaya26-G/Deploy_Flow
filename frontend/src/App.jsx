import React, { createContext, useContext, useMemo, useState, useEffect } from 'react'
import { Routes, Route, Navigate, useLocation, useNavigate, NavLink, useParams } from 'react-router-dom'
import {
  Activity, ArrowDownRight, ArrowRight, ArrowUpRight, Bell, Box, Check, CheckCircle2,
  ChevronDown, ChevronLeft, ChevronRight, CircleHelp, Clock3, Cloud, Code2, Command,
  Copy, Cpu, ExternalLink, Eye, EyeOff, FileCode2, GitBranch, Github, Globe2, HardDrive,
  LayoutDashboard, LifeBuoy, LockKeyhole, LogOut, Menu, MoreHorizontal, Plus, Search,
  Server, Settings, ShieldCheck, Sparkles, Terminal, Trash2, UploadCloud, X, Zap
} from 'lucide-react'

const Store = createContext(null)
const useStore = () => useContext(Store)

function nameFromEmail(email = '') {
  const localPart = email.split('@')[0] || 'Developer'
  return localPart.replace(/[._-]+/g, ' ').replace(/\s+/g, ' ').trim()
    .replace(/\b\w/g, character => character.toUpperCase()) || 'Developer'
}

function initialsFromName(name = '') {
  return name.trim().split(/\s+/).filter(Boolean).slice(0, 2)
    .map(part => part[0].toUpperCase()).join('') || 'D'
}

async function hashDemoPassword(password) {
  const bytes = new TextEncoder().encode(password)
  const digest = await crypto.subtle.digest('SHA-256', bytes)
  return Array.from(new Uint8Array(digest)).map(byte => byte.toString(16).padStart(2, '0')).join('')
}

function readDemoAccounts() {
  try {
    return JSON.parse(localStorage.getItem('deployflow-demo-accounts') || '[]')
  } catch {
    return []
  }
}

function getInitialSessionUser() {
  const token = localStorage.getItem('deployflow-token')
  const email = localStorage.getItem('deployflow-user')
  if (!token || !email) return ''
  return email
}

const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:9090'

async function apiCall(path, options = {}) {
  const token = localStorage.getItem('deployflow-token')
  const isFormData = options.body instanceof FormData
  const headers = {
    ...(options.body && !isFormData ? { 'Content-Type': 'application/json' } : {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(options.headers || {})
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers
  })

  if (response.status === 204) return null

  // Spring endpoints may return either JSON objects or plain text strings.
  const responseText = await response.text()
  let data = responseText

  if (responseText) {
    try {
      data = JSON.parse(responseText)
    } catch {
      data = responseText
    }
  } else {
    data = null
  }

  if (!response.ok) {
    const message = typeof data === 'string'
      ? data
      : data?.message || data?.detail || data?.error || `API request failed (${response.status})`
    throw new Error(message)
  }

  return data
}

function mapProjectFromApi(p) {
  return {
    id: String(p.id),
    name: p.name,
    type: p.applicationType,
    repo: p.repositoryUrl,
    branch: p.branchName,
    status: p.status || 'Not deployed',
    url: 'Not available yet',
    updated: p.createdAt ? new Date(p.createdAt).toLocaleDateString() : 'Just created',
    color: 'violet',
    framework: p.applicationType === 'Frontend'
      ? 'React / Vite'
      : p.applicationType === 'Backend'
        ? 'Spring Boot / Node.js'
        : 'Full-stack'
  }
}

function App() {
  const [projects, setProjects] = useState([])
  const [deployments, setDeployments] = useState([])
  const [toast, setToast] = useState('')
  const [user, setUser] = useState(() => getInitialSessionUser())
  const [displayName, setDisplayName] = useState(
    () => localStorage.getItem('deployflow-profile-name') ||
      nameFromEmail(localStorage.getItem('deployflow-user') || '')
  )

  useEffect(() => {
    if (!user || !localStorage.getItem('deployflow-token')) {
      setProjects([])
      return
    }

    let active = true

    apiCall('/api/projects')
      .then(rows => {
        if (active) setProjects(rows.map(mapProjectFromApi))
      })
      .catch(error => {
        if (active) console.error('Could not load projects:', error.message)
      })

    return () => {
      active = false
    }
  }, [user])

  const notify = (message) => {
    setToast(message)
    window.clearTimeout(window.__dfToast)
    window.__dfToast = window.setTimeout(() => setToast(''), 2800)
  }

  const value = useMemo(() => ({
    projects,
    setProjects,
    deployments,
    setDeployments,
    notify,
    user,
    setUser,
    displayName,
    setDisplayName
  }), [projects, deployments, toast, user, displayName])

  return (
    <Store.Provider value={value}>
      <Routes>
        <Route path="/login" element={<AuthPage mode="login" />} />
        <Route path="/register" element={<AuthPage mode="register" />} />
        <Route path="/*" element={<Shell />} />
      </Routes>

      {toast && (
        <div className="toast">
          <CheckCircle2 size={17} />
          {toast}
        </div>
      )}
    </Store.Provider>
  )
}

function Shell() {
  const [mobileOpen, setMobileOpen] = useState(false)
  const location = useLocation()

  const {
    user,
    setUser,
    displayName,
    projects,
    setProjects,
    setDeployments
  } = useStore()

  if (!user) return <Navigate to="/login" replace />

  const titleMap = {
    '/': 'Overview',
    '/projects': 'Projects',
    '/create-project': 'Create project',
    '/deployments': 'Deployments',
    '/settings': 'Settings'
  }

  const title = titleMap[location.pathname] ||
    (location.pathname.includes('/projects/') ? 'Project details' : 'Workspace')

  const logout = () => {
    localStorage.removeItem('deployflow-user')
    localStorage.removeItem('deployflow-profile-name')
    localStorage.removeItem('deployflow-token')

    setProjects([])
    setDeployments([])
    setUser('')

    window.location.href = '/login'
  }

  return (
    <div className="app-shell">
      <aside className={`sidebar ${mobileOpen ? 'sidebar-open' : ''}`}>
        <div className="brand">
          <div className="brand-mark"><Command size={19} /></div>
          <span>deployflow</span>
          <span className="brand-beta">BETA</span>
        </div>

        <div className="workspace-switch">
          <div className="workspace-avatar">{initialsFromName(displayName)}</div>
          <div className="workspace-copy">
            <b>{displayName}'s workspace</b>
            <small>Free workspace</small>
          </div>
          <ChevronDown size={15} />
        </div>

        <div className="nav-label">WORKSPACE</div>

        <nav className="nav-list">
          <NavItem to="/" icon={<LayoutDashboard size={18} />} label="Overview" />
          <NavItem to="/projects" icon={<Box size={18} />} label="Projects" count={projects.length} />
          <NavItem to="/create-project" icon={<Plus size={18} />} label="Create project" />
          <NavItem to="/deployments" icon={<Activity size={18} />} label="Deployments" />
        </nav>

        <div className="nav-label nav-label-spaced">PREFERENCES</div>

        <nav className="nav-list">
          <NavItem to="/settings" icon={<Settings size={18} />} label="Settings" />
        </nav>

        <div className="sidebar-bottom">
          <div className="help-card">
            <div className="help-icon"><LifeBuoy size={17} /></div>
            <b>Need a hand?</b>
            <p>Explore our quick guides and deployment docs.</p>
            <button onClick={() => alert('Documentation will be connected in a later phase.')}>
              Visit documentation <ArrowUpRight size={13} />
            </button>
          </div>

          <div className="profile-row">
            <div className="profile-avatar">{initialsFromName(displayName)}</div>
            <div className="profile-copy">
              <b>{displayName}</b>
              <small>{user}</small>
            </div>
            <button className="logout-btn" onClick={logout} title="Log out">
              <LogOut size={15} />
              <span>Logout</span>
            </button>
          </div>
        </div>
      </aside>

      {mobileOpen && (
        <div className="mobile-scrim" onClick={() => setMobileOpen(false)} />
      )}

      <main className="main-area">
        <header className="topbar">
          <button
            className="icon-btn mobile-menu"
            onClick={() => setMobileOpen(!mobileOpen)}
          >
            <Menu size={20} />
          </button>

          <div className="breadcrumbs">
            <span>Workspace</span>
            <ChevronRight size={14} />
            <b>{title}</b>
          </div>

          <div className="topbar-actions">
            <div className="search-box">
              <Search size={15} />
              <span>Search anything...</span>
              <kbd>⌘ K</kbd>
            </div>

            <button
              className="icon-btn notification-btn"
              onClick={() => alert('You are all caught up!')}
            >
              <Bell size={18} />
              <i />
            </button>

            <div className="top-account">
              <div className="top-avatar">{initialsFromName(displayName)}</div>
              <div className="top-account-copy">
                <b>{displayName}</b>
                <small>{user}</small>
              </div>
            </div>
          </div>
        </header>

        <div className="page-content">
          <Routes>
            <Route path="/" element={<Dashboard />} />
            <Route path="/projects" element={<Projects />} />
            <Route path="/create-project" element={<CreateProject />} />
            <Route path="/projects/:id" element={<ProjectDetails />} />
            <Route path="/deployments" element={<Deployments />} />
            <Route path="/settings" element={<SettingsPage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </div>

        <footer className="footer">
          <span>© 2026 DeployFlow</span>
          <span><span className="online-dot" /> All systems operational</span>
          <span>Built for shipping better software.</span>
        </footer>
      </main>
    </div>
  )
}

function NavItem({ to, icon, label, count }) {
  return (
    <NavLink
      to={to}
      end={to === '/'}
      className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
    >
      {icon}
      <span>{label}</span>
      {count && <small>{count}</small>}
    </NavLink>
  )
}

function PageHeading({ eyebrow, title, description, action }) {
  return (
    <div className="page-heading">
      <div>
        <div className="eyebrow">{eyebrow}</div>
        <h1>{title}</h1>
        <p>{description}</p>
      </div>
      {action}
    </div>
  )
}

function Button({
  children,
  variant = 'primary',
  icon,
  onClick,
  type = 'button',
  disabled = false
}) {
  return (
    <button
      type={type}
      className={`btn btn-${variant}`}
      onClick={onClick}
      disabled={disabled}
    >
      {icon}
      {children}
    </button>
  )
}

function Status({ value }) {
  const cls = value.toLowerCase().replace(' ', '-')
  return <span className={`status status-${cls}`}><i />{value}</span>
}

function Dashboard() {
  const { projects, deployments, displayName } = useStore()
  const navigate = useNavigate()
  const successful = deployments.filter(d => d.status === 'Success').length
  const greetingHour = new Date().getHours()
  const greeting = greetingHour < 12 ? 'Good morning' : greetingHour < 17 ? 'Good afternoon' : 'Good evening'
  const today = new Intl.DateTimeFormat('en', {
    weekday: 'long', month: 'long', day: 'numeric', year: 'numeric'
  }).format(new Date()).toUpperCase()

  return <>
    <PageHeading
      eyebrow={today}
      title={`${greeting}, ${displayName} 👋`}
      description="Here's what's happening across your projects today."
      action={<Button onClick={() => navigate('/create-project')} icon={<Plus size={16} />}>New project</Button>}
    />

    <div className="welcome-banner">
      <div className="banner-orb orb-one" />
      <div className="banner-orb orb-two" />
      <div className="banner-content">
        <div className="banner-tag"><Sparkles size={13} /> YOUR DEPLOYMENT WORKSPACE</div>
        <h2>From commit to cloud.<br /><em>Without the busywork.</em></h2>
        <p>Connect your repository, choose your server, and let DeployFlow handle the release process.</p>
        <button className="banner-link" onClick={() => navigate('/create-project')}>
          Deploy your first project <ArrowRight size={15} />
        </button>
      </div>

      <div className="banner-graphic">
        <div className="graphic-window">
          <div className="window-top"><i /><i /><i /><span>deployflow / pipeline</span></div>
          <div className="pipeline-step">
            <span className="pipeline-check"><Check size={12} /></span>
            <div><b>Build completed</b><small>Production bundle ready</small></div>
            <span className="pipeline-time">00:42</span>
          </div>
          <div className="pipeline-line" />
          <div className="pipeline-step">
            <span className="pipeline-check"><Check size={12} /></span>
            <div><b>Deploy to server</b><small>EC2 · ap-south-1</small></div>
            <span className="pipeline-time">00:18</span>
          </div>
          <div className="pipeline-line" />
          <div className="pipeline-step">
            <span className="pipeline-pulse"><span /></span>
            <div><b>Health check</b><small>Waiting for response</small></div>
            <span className="pipeline-live">LIVE</span>
          </div>
        </div>
      </div>
    </div>

    <div className="stats-grid">
      <StatCard label="Total projects" value={projects.length.toString().padStart(2, '0')} change="+2 this month" icon={<Box size={18} />} tone="purple" trend="up" />
      <StatCard label="Total deployments" value={deployments.length.toString().padStart(2, '0')} change="+12% this week" icon={<UploadCloud size={18} />} tone="blue" trend="up" />
      <StatCard label="Successful deployments" value={successful.toString().padStart(2, '0')} change="All-time success" icon={<CheckCircle2 size={18} />} tone="green" />
      <StatCard label="Failed deployments" value={deployments.filter(d => d.status === 'Failed').length.toString().padStart(2, '0')} change="Needs attention" icon={<Activity size={18} />} tone="orange" />
    </div>

    <div className="content-grid">
      <section className="panel project-panel">
        <div className="panel-header">
          <div><h3>Your projects</h3><p>Keep track of your applications</p></div>
          <button className="text-link" onClick={() => navigate('/projects')}>View all <ArrowRight size={14} /></button>
        </div>

        <div className="project-list">
          {projects.length ? projects.slice(0, 3).map(p => (
            <ProjectRow key={p.id} project={p} onClick={() => navigate(`/projects/${p.id}`)} />
          )) : (
            <div className="inline-empty">
              <Box size={19} />
              <b>No projects yet</b>
              <span>Create your first project to get started.</span>
              <button className="text-link" onClick={() => navigate('/create-project')}>Create project <ArrowRight size={13} /></button>
            </div>
          )}
        </div>
      </section>

      <section className="panel activity-panel">
        <div className="panel-header">
          <div><h3>Recent activity</h3><p>Latest deployment events</p></div>
          <button className="icon-btn subtle"><MoreHorizontal size={18} /></button>
        </div>

        <div className="activity-list">
          {deployments.length ? deployments.slice(0, 4).map(d => (
            <div className="activity-item" key={d.id}>
              <div className={`activity-icon ${d.status === 'Success' ? 'activity-success' : 'activity-failed'}`}>
                {d.status === 'Success' ? <Check size={15} /> : <X size={15} />}
              </div>
              <div className="activity-copy">
                <b>{d.project}</b>
                <span>{d.status === 'Success' ? 'Deployment completed' : 'Deployment failed'} · {d.id}</span>
                <small>{d.time}</small>
              </div>
              <Status value={d.status} />
            </div>
          )) : (
            <div className="inline-empty compact">
              <Activity size={18} />
              <b>No deployment activity</b>
              <span>Your deployment history will appear here.</span>
            </div>
          )}
        </div>
      </section>
    </div>

    <div className="bottom-note">
      <div className="note-icon"><Zap size={17} /></div>
      <div>
        <b>Make every push count</b>
        <span>Connect a GitHub repository to enable automatic deployments whenever you push code.</span>
      </div>
      <button onClick={() => navigate('/create-project')}>Set up CI/CD <ArrowRight size={14} /></button>
    </div>
  </>
}

function StatCard({ label, value, change, icon, tone, trend }) {
  return (
    <div className="stat-card">
      <div className="stat-top"><span>{label}</span><div className={`stat-icon ${tone}`}>{icon}</div></div>
      <div className="stat-value">{value}</div>
      <div className={`stat-change ${tone}`}>
        {trend === 'up' && <ArrowUpRight size={13} />}
        <span>{change}</span>
      </div>
    </div>
  )
}

function ProjectRow({ project, onClick }) {
  return (
    <button className="project-row" onClick={onClick}>
      <div className={`project-logo ${project.color}`}><Code2 size={19} /></div>
      <div className="project-main">
        <b>{project.name}</b>
        <span><Github size={12} />{project.repo} <span className="branch-sep">·</span> <GitBranch size={12} />{project.branch}</span>
      </div>
      <div className="project-type">{project.type}</div>
      <Status value={project.status === 'Attention' ? 'Failed' : project.status} />
      <ChevronRight size={16} className="row-chevron" />
    </button>
  )
}

function Projects() {
  const { projects } = useStore()
  const navigate = useNavigate()
  const [query, setQuery] = useState('')
  const [filter, setFilter] = useState('All')

  const filtered = projects.filter(p =>
    (filter === 'All' || p.type === filter) &&
    `${p.name} ${p.repo}`.toLowerCase().includes(query.toLowerCase())
  )

  return <>
    <PageHeading
      eyebrow="YOUR WORKSPACE"
      title="Projects"
      description="Manage your applications and their deployment environments."
      action={<Button onClick={() => navigate('/create-project')} icon={<Plus size={16} />}>New project</Button>}
    />

    <div className="toolbar">
      <div className="search-input">
        <Search size={16} />
        <input value={query} onChange={e => setQuery(e.target.value)} placeholder="Search projects..." />
      </div>
      <div className="filter-tabs">
        {['All', 'Frontend', 'Backend', 'Full-stack'].map(f => (
          <button key={f} className={filter === f ? 'selected' : ''} onClick={() => setFilter(f)}>{f}</button>
        ))}
      </div>
    </div>

    <div className="projects-grid">
      {filtered.map(p => (
        <ProjectCard key={p.id} project={p} onClick={() => navigate(`/projects/${p.id}`)} />
      ))}
      <button className="add-project-card" onClick={() => navigate('/create-project')}>
        <span><Plus size={21} /></span>
        <b>Create a new project</b>
        <small>Connect a repository and get started</small>
      </button>
    </div>

    {filtered.length === 0 && (
      <div className="empty-state"><Search size={25} /><b>No projects found</b><span>Try another search or filter.</span></div>
    )}
  </>
}

function ProjectCard({ project, onClick }) {
  return (
    <div className="project-card">
      <div className="project-card-top">
        <div className={`project-logo ${project.color}`}><Code2 size={19} /></div>
        <button className="icon-btn subtle" onClick={onClick}><MoreHorizontal size={18} /></button>
      </div>
      <h3>{project.name}</h3>
      <div className="repo-line"><Github size={13} />{project.repo}</div>
      <div className="project-card-meta">
        <span><GitBranch size={13} />{project.branch}</span>
        <span>{project.type}</span>
      </div>
      <div className="project-card-bottom">
        <Status value={project.status === 'Attention' ? 'Failed' : project.status} />
        <button className="text-link" onClick={onClick}>Details <ArrowUpRight size={14} /></button>
      </div>
    </div>
  )
}
function CreateProject() {
  const { setProjects, notify } = useStore()
  const navigate = useNavigate()
  const [step, setStep] = useState(1)
  const [form, setForm] = useState({
    name: '',
    type: 'Frontend',
    repo: '',
    branch: 'main'
  })
  const update = (key, value) => setForm(f => ({ ...f, [key]: value }))
  const [saving, setSaving] = useState(false)
  const [apiError, setApiError] = useState('')

  const submit = async (e) => {
    e.preventDefault()
    setApiError('')

    if (!form.name.trim() || !form.repo.trim()) {
      notify('Please complete the required fields.')
      return
    }

    setSaving(true)

    try {
      const created = await apiCall('/api/projects', {
        method: 'POST',
        body: JSON.stringify({
          name: form.name.trim(),
          applicationType: form.type,
          repositoryUrl: form.repo.trim(),
          branchName: form.branch.trim() || 'main'
        })
      })

      const project = mapProjectFromApi(created)
      setProjects(prev => [project, ...prev.filter(p => p.id !== project.id)])
      notify('Project saved to PostgreSQL.')
      navigate(`/projects/${project.id}`)
    } catch (error) {
      setApiError(error.message || 'Unable to create project.')
    } finally {
      setSaving(false)
    }
  }

  return <>
    <PageHeading
      eyebrow="GET STARTED"
      title="Create a project"
      description="A few details are all it takes to prepare your first deployment."
    />

    <div className="create-layout">
      <div className="form-panel panel">
        <div className="stepper">
          <div className={`step ${step >= 1 ? 'current' : ''}`}>
            <span>01</span>
            <div><b>Project details</b><small>Name and repository</small></div>
          </div>
          <div className="step-line" />
          <div className={`step ${step >= 2 ? 'current' : ''}`}>
            <span>02</span>
            <div><b>Review</b><small>Confirm configuration</small></div>
          </div>
        </div>

        {step === 1 ? (
          <form onSubmit={e => {
            e.preventDefault()
            if (!form.name || !form.repo) {
              notify('Enter a project name and repository URL.')
              return
            }
            setStep(2)
          }}>
            <div className="form-section-title">
              <h3>Project information</h3>
              <p>Give your project a name and connect its source repository.</p>
            </div>

            <label className="field-label">
              Project name <em>*</em>
              <input
                className="field"
                placeholder="e.g. my-awesome-app"
                value={form.name}
                onChange={e => update('name', e.target.value)}
              />
              <small className="field-hint">Use a short, memorable name for your application.</small>
            </label>

            <label className="field-label">
              Application type <em>*</em>
              <div className="type-options">
                {[
                  { name: 'Frontend', desc: 'Websites and client-side apps', icon: <Globe2 size={19} /> },
                  { name: 'Backend', desc: 'APIs and server applications', icon: <Server size={19} /> },
                  { name: 'Full-stack', desc: 'Frontend + backend together', icon: <LayersIcon /> }
                ].map(t => (
                  <button
                    type="button"
                    key={t.name}
                    className={`type-option ${form.type === t.name ? 'chosen' : ''}`}
                    onClick={() => update('type', t.name)}
                  >
                    <span className="type-option-icon">{t.icon}</span>
                    <b>{t.name}</b>
                    <small>{t.desc}</small>
                    {form.type === t.name && <CheckCircle2 className="type-check" size={16} />}
                  </button>
                ))}
              </div>
            </label>

            <label className="field-label">
              GitHub repository URL <em>*</em>
              <div className="input-with-icon">
                <Github size={16} />
                <input
                  className="field"
                  placeholder="https://github.com/username/repository"
                  value={form.repo}
                  onChange={e => update('repo', e.target.value)}
                />
              </div>
              <small className="field-hint">Your repository should be accessible to the account you connect later.</small>
            </label>

            <label className="field-label">
              Deployment branch
              <input
                className="field"
                value={form.branch}
                onChange={e => update('branch', e.target.value)}
                placeholder="main"
              />
            </label>

            <div className="form-actions">
              <span><LockKeyhole size={13} /> Your source code stays yours.</span>
              <Button type="submit">Continue <ArrowRight size={15} /></Button>
            </div>
          </form>
        ) : (
          <div className="review-step">
            {apiError && <div className="auth-error" role="alert">{apiError}</div>}
            <div className="review-icon"><CheckCircle2 size={27} /></div>
            <h3>Ready to create your project?</h3>
            <p>Review the details below. You can configure your server and build settings after creation.</p>
            <div className="review-list">
              <ReviewRow label="Project name" value={form.name} />
              <ReviewRow label="Application type" value={form.type} />
              <ReviewRow label="Repository" value={form.repo} />
              <ReviewRow label="Branch" value={form.branch} />
            </div>
            <div className="form-actions">
              <Button variant="secondary" onClick={() => setStep(1)}>
                <ChevronLeft size={15} /> Back
              </Button>
              <Button onClick={submit} disabled={saving}>
                {saving ? 'Saving...' : 'Create project'} <ArrowRight size={15} />
              </Button>
            </div>
          </div>
        )}
      </div>

      <aside className="side-guide">
        <div className="guide-art">
          <div className="guide-art-icon"><GitBranch size={24} /></div>
          <div className="guide-art-line" />
          <div className="guide-art-icon"><Cloud size={24} /></div>
          <div className="guide-art-line" />
          <div className="guide-art-icon"><Globe2 size={24} /></div>
        </div>
        <h3>From repository to running app</h3>
        <p>DeployFlow will guide you through connecting GitHub, configuring your EC2 server and choosing how your app should be built.</p>
        <div className="guide-points">
          <span><CheckCircle2 size={15} /> Guided server setup</span>
          <span><CheckCircle2 size={15} /> Build configuration</span>
          <span><CheckCircle2 size={15} /> Automatic deployments</span>
        </div>
        <div className="guide-tip">
          <Sparkles size={16} />
          <span><b>New to deployments?</b> No worries. We'll walk through each step together.</span>
        </div>
      </aside>
    </div>
  </>
}

function LayersIcon() {
  return <Box size={19} />
}

function ReviewRow({ label, value }) {
  return <div className="review-row"><span>{label}</span><b>{value}</b></div>
}

function ProjectDetails() {
  const { id } = useParams()
  const { projects, setProjects, notify } = useStore()
  const [deploying, setDeploying] = useState(false)
  const navigate = useNavigate()
  const project = projects.find(p => p.id === id)
  const [tab, setTab] = useState('Overview')
const handleDeploy = async () => {
  if (deploying) return

  setDeploying(true)

  setProjects(prev => prev.map(p =>
    p.id === id ? { ...p, status: 'Deploying' } : p
  ))

  try {
    const result = await apiCall(
      `/api/deployments/projects/${id}/deploy`,
      { method: 'POST' }
    )

    setProjects(prev => prev.map(p =>
      p.id === id
        ? { ...p, status: 'Deployed', url: result.url }
        : p
    ))

    notify('Deployment successful!')
  } catch (error) {
    setProjects(prev => prev.map(p =>
      p.id === id ? { ...p, status: 'Failed' } : p
    ))

    notify(error.message || 'Deployment failed')
  } finally {
    setDeploying(false)
  }
}
  if (!project) {
    return (
      <div className="empty-state">
        <b>Project not found</b>
        <button className="text-link" onClick={() => navigate('/projects')}>Back to projects</button>
      </div>
    )
  }

  return <>
    <button className="back-link" onClick={() => navigate('/projects')}>
      <ChevronLeft size={15} /> All projects
    </button>

    <div className="detail-heading">
      <div className={`project-logo large ${project.color}`}><Code2 size={23} /></div>
      <div className="detail-title">
        <div className="eyebrow">PROJECT / {project.id}</div>
        <h1>{project.name}</h1>
        <div className="repo-line">
          <Github size={13} />{project.repo}
          <span>·</span>
          <GitBranch size={13} />{project.branch}
        </div>
      </div>
      <div className="detail-actions">
        <Button
  onClick={handleDeploy}
  disabled={deploying}
  icon={<UploadCloud size={15} />}
>
  {deploying ? 'Deploying...' : 'Deploy'}
</Button>
      </div>
    </div>

    <div className="detail-tabs">
      {['Overview', 'GitHub', 'Server', 'Build settings'].map(t => (
        <button className={tab === t ? 'active' : ''} onClick={() => setTab(t)} key={t}>{t}</button>
      ))}
    </div>

    {tab === 'Overview' ? (
      <>
        <div className="detail-grid">
          <div className="panel detail-info">
            <div className="panel-header">
              <div><h3>Project overview</h3><p>Essential information about this application</p></div>
              <button className="icon-btn subtle"><MoreHorizontal size={18} /></button>
            </div>
            <div className="info-grid">
              <InfoCell label="Application type" value={project.type} icon={<Box size={16} />} />
              <InfoCell label="Framework" value={project.framework} icon={<Code2 size={16} />} />
              <InfoCell label="Production branch" value={project.branch} icon={<GitBranch size={16} />} />
              <InfoCell label="Last activity" value={project.updated} icon={<Clock3 size={16} />} />
            </div>
          </div>

          <div className="panel live-panel">
            <div className="panel-header">
              <div><h3>Live environment</h3><p>Your production endpoint</p></div>
              <Globe2 size={17} className="muted" />
            </div>
            <div className="live-preview">
              <div className="live-preview-icon"><Globe2 size={21} /></div>
              <b>{project.url}</b>
              <span>{project.url === 'Not available yet' ? 'Deploy your app to get a live URL' : 'Production URL'}</span>
            </div>
           <button
  className="outline-wide"
  onClick={() => {
    if (project.url !== 'Not available yet') {
      window.open(project.url, '_blank', 'noopener,noreferrer')
    } else {
      notify('Deploy your project first.')
    }
  }}
>
  Open live site <ExternalLink size={14} />
</button>
          </div>
        </div>

        <div className="panel next-steps">
          <div>
            <div className="eyebrow">NEXT STEP</div>
            <h3>Connect your deployment environment</h3>
            <p>Configure your GitHub repository and EC2 server before deploying.</p>
          </div>
          <div className="next-step-actions">
            <Button variant="secondary" onClick={() => setTab('GitHub')} icon={<Github size={15} />}>Configure GitHub</Button>
            <Button onClick={() => setTab('Server')} icon={<Server size={15} />}>Set up server</Button>
          </div>
        </div>
      </>
    ) : (
      <ConfigurationTab tab={tab} notify={notify} project={project} />
    )}
  </>
}

function InfoCell({ label, value, icon }) {
  return (
    <div className="info-cell">
      <span>{icon}{label}</span>
      <b>{value}</b>
    </div>
  )
}

/* GitHub and Server Configuration */

function ConfigurationTab({ tab, notify, project }) {
  const { setProjects } = useStore()

  const [connecting, setConnecting] = useState(false)
  const [loading, setLoading] = useState(false)
  const [disconnecting, setDisconnecting] = useState(false)
  const [saving, setSaving] = useState(false)

  const [connection, setConnection] = useState(null)
  const [repositories, setRepositories] = useState([])
  const [selectedRepo, setSelectedRepo] = useState(null)
  const [branches, setBranches] = useState([])
  const [selectedBranch, setSelectedBranch] = useState(project?.branch || 'main')
  const [error, setError] = useState('')

  // Build configuration states
  const [rootDirectory, setRootDirectory] = useState('./')
  const [installCommand, setInstallCommand] = useState('npm install')
  const [buildCommand, setBuildCommand] = useState('npm run build')
  const [outputDirectory, setOutputDirectory] = useState('dist')
  const [startCommand, setStartCommand] = useState('')
  const [applicationPort, setApplicationPort] = useState('3000')

  // Server configuration states
  const [serverIp, setServerIp] = useState('')
  const [sshUsername, setSshUsername] = useState('ubuntu')
  const [serverLoading, setServerLoading] = useState(false)
  const [serverSaving, setServerSaving] = useState(false)
  const [serverConfigured, setServerConfigured] = useState(false)
  const [privateKeyFile, setPrivateKeyFile] = useState(null)
  const [sshKeyUploaded, setSshKeyUploaded] = useState(false)

  // EC2 prerequisite checks and command output
  const [sshStatus, setSshStatus] = useState('Not tested')
  const [gitStatus, setGitStatus] = useState('Not checked')
  const [dockerStatus, setDockerStatus] = useState('Not checked')
  const [serverAction, setServerAction] = useState('')
  const [serverOutput, setServerOutput] = useState('')


  // Backend configuration states
  const [backendRootDirectory, setBackendRootDirectory] = useState('backend')
  const [backendBuildCommand, setBackendBuildCommand] = useState(
    'mvn clean package -DskipTests'
  )
  const [backendArtifactPath, setBackendArtifactPath] = useState('target/*.jar')
  const [backendStartCommand, setBackendStartCommand] = useState(
    'java -jar target/app.jar'
  )
  const [backendApplicationPort, setBackendApplicationPort] = useState('8080')

  // Load GitHub connection
  useEffect(() => {
    if (tab !== 'GitHub') return

    let active = true

    const loadGitHub = async () => {
      setLoading(true)
      setError('')

      try {
        const status = await apiCall('/api/github/status')

        if (!active) return

        setConnection(status)

        if (status.connected) {
          const repos = await apiCall('/api/github/repositories')

          if (!active) return

          setRepositories(repos || [])

          const currentRepo = (repos || []).find(
            repo =>
              repo.htmlUrl?.replace(/\/$/, '') ===
              project?.repo?.replace(/\/$/, '')
          )

          if (currentRepo) {
            setSelectedRepo(currentRepo)
          } else {
            setSelectedRepo(null)
            setBranches([])
          }
        } else {
          setRepositories([])
          setSelectedRepo(null)
          setBranches([])
        }

        const params = new URLSearchParams(window.location.search)

        if (params.get('github') === 'connected') {
          notify('GitHub connected successfully!')
          window.history.replaceState({}, document.title, window.location.pathname)
        } else if (params.get('github') === 'error') {
          notify('GitHub authorization failed. Please try again.')
          window.history.replaceState({}, document.title, window.location.pathname)
        }
      } catch (err) {
        if (active) setError(err.message || 'Unable to load GitHub connection.')
      } finally {
        if (active) setLoading(false)
      }
    }

    loadGitHub()

    return () => {
      active = false
    }
  }, [tab, project?.id])

  // Fetch branches whenever a repository is selected
  useEffect(() => {
    if (tab !== 'GitHub' || !selectedRepo) {
      setBranches([])
      return
    }

    let active = true

    const loadBranches = async () => {
      setLoading(true)
      setError('')
      setBranches([])

      try {
        const [owner, repo] = selectedRepo.fullName.split('/')

        const data = await apiCall(
          `/api/github/repositories/branches?owner=${encodeURIComponent(owner)}&repo=${encodeURIComponent(repo)}`
        )

        if (!active) return

        setBranches(data || [])

        const existingBranch = (data || []).find(
          branch => branch.name === project?.branch
        )

        const defaultBranch = (data || []).find(
          branch => branch.name === selectedRepo.defaultBranch
        )

        setSelectedBranch(
          existingBranch?.name ||
          defaultBranch?.name ||
          data?.[0]?.name ||
          ''
        )
      } catch (err) {
        if (active) setError(err.message || 'Unable to load repository branches.')
      } finally {
        if (active) setLoading(false)
      }
    }

    loadBranches()

    return () => {
      active = false
    }
  }, [selectedRepo, tab, project?.id])

  // Load EC2 server configuration
  useEffect(() => {
    if (tab !== 'Server') return

    let active = true

    const loadServerConfiguration = async () => {
      setServerLoading(true)

      try {
        const data = await apiCall(`/api/projects/${project.id}/server-config`)

        if (!active) return

        setServerIp(data.publicIpAddress || '')
        setSshUsername(data.sshUsername || 'ubuntu')
        setServerConfigured(data.configured === true)
        setSshKeyUploaded(data.sshKeyUploaded === true)
      } catch (error) {
        if (active) notify(error.message || 'Unable to load server configuration.')
      } finally {
        if (active) setServerLoading(false)
      }
    }

    loadServerConfiguration()

    return () => {
      active = false
    }
  }, [tab, project.id])

  // Connect GitHub
  const connectGitHub = async () => {
    setConnecting(true)

    try {
      const data = await apiCall('/api/github/oauth/start', {
        method: 'POST'
      })

      if (!data?.authorizationUrl) {
        throw new Error('GitHub authorization URL was not returned.')
      }

      window.location.assign(data.authorizationUrl)
    } catch (err) {
      notify(err.message || 'Unable to start GitHub connection.')
      setConnecting(false)
    }
  }

  // Disconnect GitHub
  const disconnectGitHub = async () => {
    if (!window.confirm('Are you sure you want to disconnect GitHub?')) return

    setDisconnecting(true)

    try {
      await apiCall('/api/github/connection', { method: 'DELETE' })

      setConnection({ connected: false })
      setRepositories([])
      setSelectedRepo(null)
      setBranches([])

      notify('GitHub disconnected successfully.')
    } catch (err) {
      notify(err.message || 'Unable to disconnect GitHub.')
    } finally {
      setDisconnecting(false)
    }
  }

  // Save repository and branch
  const saveRepository = async () => {
    if (!selectedRepo || !selectedBranch) {
      notify('Select a repository and branch first.')
      return
    }

    setSaving(true)
    setError('')

    try {
      const updated = await apiCall(
        `/api/projects/${project.id}/repository`,
        {
          method: 'PATCH',
          body: JSON.stringify({
            repositoryUrl: selectedRepo.htmlUrl,
            branchName: selectedBranch
          })
        }
      )

      const mapped = mapProjectFromApi(updated)

      setProjects(previous =>
        previous.map(item => item.id === mapped.id ? mapped : item)
      )

      notify('Repository and branch saved to PostgreSQL!')
    } catch (err) {
      setError(err.message || 'Unable to save repository configuration.')
    } finally {
      setSaving(false)
    }
  }


  // Load saved build configuration
  useEffect(() => {
    if (tab !== 'Build settings') return

    let active = true

    const loadBuildConfiguration = async () => {
      try {
        const data = await apiCall(
          `/api/projects/${project.id}/build-config`
        )

        if (!active || !data) return

        // Frontend settings
        setRootDirectory(data.rootDirectory || './')
        setInstallCommand(data.installCommand || 'npm install')
        setBuildCommand(data.buildCommand || 'npm run build')
        setOutputDirectory(data.outputDirectory || 'dist')
        setStartCommand(data.startCommand || '')
        setApplicationPort(String(data.applicationPort || 3000))

        // Backend settings
        setBackendRootDirectory(data.backendRootDirectory || 'backend')
        setBackendBuildCommand(
          data.backendBuildCommand || 'mvn clean package -DskipTests'
        )
        setBackendArtifactPath(
          data.backendArtifactPath || 'target/*.jar'
        )
        setBackendStartCommand(
          data.backendStartCommand || 'java -jar target/app.jar'
        )
        setBackendApplicationPort(
          String(data.backendApplicationPort || 8080)
        )

      } catch (error) {
        if (active) {
          notify(error.message || 'Unable to load build configuration.')
        }
      }
    }

    loadBuildConfiguration()

    return () => {
      active = false
    }
  }, [tab, project.id])

  // Save build settings
  const saveBuildConfiguration = async () => {
    if (!rootDirectory.trim() || !buildCommand.trim()) {
      notify('Please enter the required build settings.')
      return
    }

    setSaving(true)

    try {
      await apiCall(`/api/projects/${project.id}/build-config`, {
        method: 'PUT',
      
body: JSON.stringify({
  // Frontend configuration
  rootDirectory,
  installCommand,
  buildCommand,
  outputDirectory,
  startCommand,
  applicationPort: Number(applicationPort),

  // Backend configuration
  backendRootDirectory,
  backendBuildCommand,
  backendArtifactPath,
  backendStartCommand,
  backendApplicationPort: Number(backendApplicationPort)
})

      })

      notify('Build configuration saved successfully!')
    } catch (error) {
      notify(error.message || 'Unable to save build configuration.')
    } finally {
      setSaving(false)
    }
  }

  // Save EC2 server configuration using multipart/form-data
  const saveServerConfiguration = async () => {
    if (!serverIp.trim() || !sshUsername.trim()) {
      notify('Enter EC2 IP address and SSH username.')
      return
    }

    if (!sshKeyUploaded && !privateKeyFile) {
      notify('Please select your SSH private key (.pem) file.')
      return
    }

    if (privateKeyFile) {
      if (!privateKeyFile.name.toLowerCase().endsWith('.pem')) {
        notify('Please select a .pem file.')
        return
      }

      if (privateKeyFile.size > 64 * 1024) {
        notify('Private key must be smaller than 64 KB.')
        return
      }
    }

    const formData = new FormData()
    formData.append('publicIpAddress', serverIp.trim())
    formData.append('sshUsername', sshUsername.trim())

    if (privateKeyFile) {
      formData.append('privateKey', privateKeyFile)
    }

    setServerSaving(true)

    try {
      const data = await apiCall(
        `/api/projects/${project.id}/server-config`,
        {
          method: 'PUT',
          body: formData
        }
      )

      setServerConfigured(data.configured === true)
      setSshKeyUploaded(data.sshKeyUploaded === true)
      setPrivateKeyFile(null)

      notify(data.configured
        ? 'Server configuration saved successfully!'
        : 'Server configuration is incomplete.'
      )
    } catch (error) {
      notify(error.message || 'Unable to save server configuration.')
    } finally {
      setServerSaving(false)
    }
  }

  // Run one of the server-management endpoints. These backend methods return plain text.
  const runServerAction = async (action, endpoint, method = 'GET') => {
    if (serverAction) return null

    setServerAction(action)
    setServerOutput(`${action} in progress...`)

    try {
      const result = await apiCall(
        `/api/projects/${project.id}/${endpoint}`,
        { method }
      )
      const output = typeof result === 'string'
        ? result
        : result?.message || JSON.stringify(result, null, 2)

      setServerOutput(output || `${action} completed successfully.`)
      return output
    } catch (err) {
      setServerOutput(err.message || `${action} failed.`)
      throw err
    } finally {
      setServerAction('')
    }
  }

  const testSshConnection = async () => {
    setSshStatus('Testing')
    try {
      await runServerAction('SSH connection test', 'test-connection', 'POST')
      setSshStatus('Connected')
      notify('SSH connection successful!')
      return true
    } catch (err) {
      setSshStatus('Failed')
      notify(err.message || 'SSH connection failed.')
      return false
    }
  }

  const checkGit = async () => {
    setGitStatus('Checking')
    try {
      const output = await runServerAction('Git check', 'check-git')
      setGitStatus('Installed')
      setServerOutput(output || 'Git is installed.')
      notify('Git is installed on your EC2 instance.')
      return true
    } catch (err) {
      setGitStatus('Missing')
      notify(err.message || 'Git is not installed.')
      return false
    }
  }

  const installGit = async () => {
    setGitStatus('Installing')
    try {
      const output = await runServerAction('Git installation', 'install-git', 'POST')
      setGitStatus('Installed')
      setServerOutput(output || 'Git installation completed.')
      notify('Git installed successfully!')
    } catch (err) {
      setGitStatus('Failed')
      notify(err.message || 'Git installation failed.')
    }
  }

  const checkDocker = async () => {
    setDockerStatus('Checking')
    try {
      const output = await runServerAction('Docker check', 'check-docker')
      setDockerStatus('Installed')
      setServerOutput(output || 'Docker is installed.')
      notify('Docker is installed on your EC2 instance.')
      return true
    } catch (err) {
      setDockerStatus('Missing')
      notify(err.message || 'Docker is not installed.')
      return false
    }
  }

  const installDocker = async () => {
    setDockerStatus('Installing')
    try {
      const output = await runServerAction('Docker installation', 'install-docker', 'POST')
      setDockerStatus('Installed')
      setServerOutput(output || 'Docker installation completed.')
      notify('Docker installed successfully!')
    } catch (err) {
      setDockerStatus('Failed')
      notify(err.message || 'Docker installation failed.')
    }
  }

  const checkAllRequirements = async () => {
    if (!serverConfigured) {
      notify('Save your EC2 configuration before checking requirements.')
      return
    }

    const sshConnected = await testSshConnection()
    if (!sshConnected) return

    const gitInstalled = await checkGit()
    if (!gitInstalled) {
      notify('Git is missing. Use Install Git to install it.')
    }

    const dockerInstalled = await checkDocker()
    if (!dockerInstalled) {
      notify('Docker is missing. Use Install Docker to install it.')
    }

    if (gitInstalled && dockerInstalled) {
      notify('EC2 is ready: SSH, Git and Docker are available.')
    }
  }

  // GITHUB TAB
  if (tab === 'GitHub') {
    const connected = connection?.connected === true

    return (
      <div className="panel config-panel">
        <div className="config-heading">
          <div className="config-icon">
            <Github size={22} />
          </div>

          <div>
            <h3>GitHub connection</h3>
            <p>Connect your account and configure this project's source.</p>
          </div>

          <Status value={
            loading
              ? 'Loading'
              : connected
                ? 'Connected'
                : 'Not connected'
          } />
        </div>

        {error && (
          <div className="auth-error" role="alert">
            {error}
          </div>
        )}

        {loading && (
          <div className="config-callout">
            <Clock3 size={17} />
            <span>Loading GitHub information...</span>
          </div>
        )}

        {!loading && !connected && (
          <>
            <div className="config-callout">
              <ShieldCheck size={17} />
              <span>
                Authorize DeployFlow to access your GitHub repositories.
              </span>
            </div>

            <Button onClick={connectGitHub} disabled={connecting}>
              {connecting ? 'Connecting...' : 'Connect GitHub'}
            </Button>
          </>
        )}

        {!loading && connected && (
          <>
            <div className="config-callout">
              <CheckCircle2 size={17} />
              <span>
                Connected as <strong>{connection.githubLogin}</strong>
              </span>
            </div>

            <div className="panel-header">
              <div>
                <h3>Select repository</h3>
                <p>Choose the source repository for {project.name}.</p>
              </div>

              <Button
                variant="secondary"
                disabled={loading}
                onClick={async () => {
                  try {
                    setLoading(true)

                    const repos = await apiCall('/api/github/repositories')

                    setRepositories(repos || [])
                    notify('Repositories refreshed.')
                  } catch (err) {
                    notify(err.message)
                  } finally {
                    setLoading(false)
                  }
                }}
              >
                Refresh
              </Button>
            </div>

            {repositories.length === 0 ? (
              <div className="inline-empty">
                <Github size={20} />
                <b>No repositories found</b>
                <span>Check your GitHub permissions.</span>
              </div>
            ) : (
              <div className="project-list">
                {repositories.map(repo => (
                  <button
                    type="button"
                    key={repo.id}
                    className="project-row"
                    onClick={() => {
                      setSelectedRepo(repo)
                      setSelectedBranch('')
                      setBranches([])
                    }}
                  >
                    <div className="project-logo violet">
                      <Github size={19} />
                    </div>

                    <div className="project-main">
                      <b>{repo.fullName}</b>
                      <span>{repo.description || 'No description'}</span>
                    </div>

                    <div className="project-type">
                      {repo.isPrivate ? 'Private' : 'Public'}
                    </div>

                    <Status value={
                      selectedRepo?.id === repo.id
                        ? 'Selected'
                        : 'Available'
                    } />
                  </button>
                ))}
              </div>
            )}

            {selectedRepo && (
              <>
                <div className="config-callout">
                  <CheckCircle2 size={17} />
                  <span>
                    Repository: <strong>{selectedRepo.fullName}</strong>
                  </span>
                </div>

                <label className="field-label">
                  Select deployment branch

                  <select
                    className="field"
                    value={selectedBranch}
                    onChange={e => setSelectedBranch(e.target.value)}
                    disabled={loading || branches.length === 0}
                  >
                    {branches.map(branch => (
                      <option key={branch.name} value={branch.name}>
                        {branch.name}
                        {branch.isProtected ? ' (Protected)' : ''}
                      </option>
                    ))}
                  </select>
                </label>



                {branches.length === 0 && !loading && (
                  <div className="config-callout">
                    <GitBranch size={17} />
                    <span>No branches found for this repository.</span>
                  </div>
                )}

                <Button
                  onClick={saveRepository}
                  disabled={saving || !selectedBranch}
                >
                  {saving ? 'Saving...' : 'Save repository configuration'}
                </Button>
              </>
            )}

            <div className="settings-divider" />

            <Button
              variant="secondary"
              onClick={disconnectGitHub}
              disabled={disconnecting}
            >
              {disconnecting ? 'Disconnecting...' : 'Disconnect GitHub'}
            </Button>
          </>
        )}
      </div>
    )
  }

  // SERVER TAB
  if (tab === 'Server') {
    return (
      <div className="panel config-panel">

        <div className="config-heading">
          <div className="config-icon">
            <Server size={22} />
          </div>

          <div>
            <h3>EC2 server configuration</h3>
            <p>Choose the Ubuntu instance where this project will run.</p>
          </div>

          <Status
            value={serverConfigured ? 'Configured' : 'Not configured'}
          />
        </div>

        <div className="guide-callout">
          <div className="guide-callout-icon">
            <CircleHelp size={19} />
          </div>

          <div>
            <b>You'll need an Ubuntu EC2 instance</b>
            <p>
              Create your AWS account, launch an Ubuntu instance
              and prepare its environment before connecting it here.
            </p>
          </div>
        </div>

        {serverLoading && (
          <div className="config-callout">
            <Clock3 size={17} />
            <span>Loading server configuration...</span>
          </div>
        )}

        <label className="field-label">
          EC2 public IP address

          <input
            className="field"
            value={serverIp}
            onChange={e => setServerIp(e.target.value)}
            placeholder="e.g. 13.201.XX.XX"
            disabled={serverLoading || serverSaving}
          />
        </label>

        <label className="field-label">
          SSH username

          <input
            className="field"
            value={sshUsername}
            onChange={e => setSshUsername(e.target.value)}
            placeholder="ubuntu"
            disabled={serverLoading || serverSaving}
          />
        </label>

        <label className="field-label">
          SSH private key (.pem)

          <input
            className="field"
            type="file"
            accept=".pem"
            onChange={e => {
              setPrivateKeyFile(e.target.files?.[0] || null)
            }}
            disabled={serverLoading || serverSaving}
          />

          <small className="field-hint">
            Upload the private key downloaded when you created your EC2 instance.
            Maximum file size: 64 KB.
          </small>
        </label>

        {privateKeyFile && (
          <div className="config-callout">
            <CheckCircle2 size={17} />
            <span>
              Selected key: <strong>{privateKeyFile.name}</strong>
            </span>
          </div>
        )}

        {!privateKeyFile && sshKeyUploaded && (
          <div className="config-callout">
            <ShieldCheck size={17} />
            <span>
              An SSH private key is already saved securely for this project.
            </span>
          </div>
        )}

        <Button
          onClick={saveServerConfiguration}
          disabled={serverLoading || serverSaving}
        >
          {serverLoading
            ? 'Loading...'
            : serverSaving
              ? 'Saving...'
              : 'Save server configuration'}
        </Button>

        <div className="settings-divider" />

        <div className="settings-divider" />

        <div className="panel-header">
          <div>
            <h3>EC2 environment checks</h3>
            <p>Verify SSH access and install the tools required for deployment.</p>
          </div>
        </div>

        <div className="config-callout">
          <ShieldCheck size={17} />
          <span>SSH: <strong>{sshStatus}</strong></span>
        </div>
        <div className="config-callout">
          <GitBranch size={17} />
          <span>Git: <strong>{gitStatus}</strong></span>
        </div>
        <div className="config-callout">
          <Terminal size={17} />
          <span>Docker: <strong>{dockerStatus}</strong></span>
        </div>

        <Button
          onClick={checkAllRequirements}
          disabled={!serverConfigured || serverLoading || serverSaving || Boolean(serverAction)}
        >
          {serverAction ? 'Working...' : 'Check all requirements'}
        </Button>

        <div className="server-action-grid">
          <Button
            variant="secondary"
            onClick={testSshConnection}
            disabled={!serverConfigured || Boolean(serverAction)}
          >
            Test SSH
          </Button>
          <Button
            variant="secondary"
            onClick={checkGit}
            disabled={!serverConfigured || Boolean(serverAction)}
          >
            Check Git
          </Button>
          <Button
            variant="secondary"
            onClick={installGit}
            disabled={!serverConfigured || Boolean(serverAction)}
          >
            Install Git
          </Button>
          <Button
            variant="secondary"
            onClick={checkDocker}
            disabled={!serverConfigured || Boolean(serverAction)}
          >
            Check Docker
          </Button>
          <Button
            variant="secondary"
            onClick={installDocker}
            disabled={!serverConfigured || Boolean(serverAction)}
          >
            Install Docker
          </Button>
        </div>

        {serverOutput && (
          <div className="server-output">
            <div className="server-output-heading">
              <Terminal size={15} />
              <strong>Server output</strong>
            </div>
            <pre>{serverOutput}</pre>
          </div>
        )}

      </div>
    )
  }

  // BUILD CONFIGURATION TAB
  return (
    <div className="panel config-panel">

      <div className="config-heading">
        <div className="config-icon">
          <Terminal size={22} />
        </div>

        <div>
          <h3>Build configuration</h3>
          <p>
            Configure how DeployFlow builds and runs your application.
          </p>
        </div>

        <Status value="Configured" />
      </div>

      <label className="field-label">
        Application type

        <input
          className="field"
          value={project?.type || 'Frontend'}
          readOnly
        />
      </label>

      <label className="field-label">
        Project root directory

        <input
          className="field"
          value={rootDirectory}
          onChange={e => setRootDirectory(e.target.value)}
          placeholder="./"
        />
      </label>

      <label className="field-label">
        Install command

        <input
          className="field"
          value={installCommand}
          onChange={e => setInstallCommand(e.target.value)}
          placeholder="npm install"
        />
      </label>

      <label className="field-label">
        Build command

        <input
          className="field"
          value={buildCommand}
          onChange={e => setBuildCommand(e.target.value)}
          placeholder="npm run build"
        />
      </label>

      <label className="field-label">
        Output directory

        <input
          className="field"
          value={outputDirectory}
          onChange={e => setOutputDirectory(e.target.value)}
          placeholder="dist"
        />
      </label>

      <label className="field-label">
        Start command

        <input
          className="field"
          value={startCommand}
          onChange={e => setStartCommand(e.target.value)}
          placeholder="e.g. npm start"
        />
      </label>

      <label className="field-label">
        Application port

        <input
          className="field"
          type="number"
          min="1"
          max="65535"
          value={applicationPort}
          onChange={e => setApplicationPort(e.target.value)}
          placeholder="3000"
        />
      </label>

{/* Backend Configuration - Full-stack only */}
{project?.type === 'Full-stack' && (
  <>
    <div className="settings-divider" />

    <div className="config-heading">
      <div className="config-icon">
        <Terminal size={22} />
      </div>
      <div>
        <h3>Backend Configuration</h3>
        <p>Configure your Spring Boot backend.</p>
      </div>
    </div>

    <label className="field-label">
      Backend project root directory
      <input
        className="field"
        value={backendRootDirectory}
        onChange={e => setBackendRootDirectory(e.target.value)}
        placeholder="backend"
      />
    </label>

    <label className="field-label">
      Backend build command
      <input
        className="field"
        value={backendBuildCommand}
        onChange={e => setBackendBuildCommand(e.target.value)}
        placeholder="mvn clean package -DskipTests"
      />
    </label>

    <label className="field-label">
      JAR artifact path
      <input
        className="field"
        value={backendArtifactPath}
        onChange={e => setBackendArtifactPath(e.target.value)}
        placeholder="target/*.jar"
      />
    </label>

    <label className="field-label">
      Backend start command
      <input
        className="field"
        value={backendStartCommand}
        onChange={e => setBackendStartCommand(e.target.value)}
        placeholder="java -jar target/app.jar"
      />
    </label>

    <label className="field-label">
      Backend application port
      <input
        className="field"
        type="number"
        min="1"
        max="65535"
        value={backendApplicationPort}
        onChange={e => setBackendApplicationPort(e.target.value)}
        placeholder="8080"
      />
    </label>
  </>
)}

      <div className="config-callout">
        <FileCode2 size={17} />
        <span>
          These settings define how your application will be built
          and started during deployment.
        </span>
      </div>

      <Button
        onClick={saveBuildConfiguration}
        disabled={saving}
      >
        {saving ? 'Saving...' : 'Save build configuration'}
      </Button>

    </div>
  )
}

function Deployments() {
  const { deployments } = useStore()
  const [filter, setFilter] = useState('All')

  const filtered = deployments.filter(
    d => filter === 'All' || d.status === filter
  )

  return (
    <>
      <PageHeading
        eyebrow="RELEASE ACTIVITY"
        title="Deployments"
        description="A complete timeline of builds and releases across your workspace."
        action={
          <Button
            variant="secondary"
            icon={<DownloadIcon />}
            onClick={() => alert('Export will be available after backend integration.')}
          >
            Export history
          </Button>
        }
      />

      <div className="deployment-summary">
        <div>
          <span>Total deployments</span>
          <b>{deployments.length}</b>
        </div>
        <div>
          <span>Successful</span>
          <b className="success-text">
            {deployments.filter(d => d.status === 'Success').length}
          </b>
        </div>
        <div>
          <span>Failed</span>
          <b className="danger-text">
            {deployments.filter(d => d.status === 'Failed').length}
          </b>
        </div>
        <div>
          <span>Average duration</span>
          <b>1m 31s</b>
        </div>
      </div>

      <div className="panel table-panel">
        <div className="table-toolbar">
          <div>
            <h3>All deployments</h3>
            <p>Review the status of every release.</p>
          </div>

          <div className="filter-tabs">
            {['All', 'Success', 'Failed'].map(f => (
              <button
                key={f}
                className={filter === f ? 'selected' : ''}
                onClick={() => setFilter(f)}
              >
                {f}
              </button>
            ))}
          </div>
        </div>

        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                <th>DEPLOYMENT</th>
                <th>PROJECT</th>
                <th>COMMIT</th>
                <th>TRIGGER</th>
                <th>DATE</th>
                <th>DURATION</th>
                <th>STATUS</th>
              </tr>
            </thead>

            <tbody>
              {filtered.map(d => (
                <tr key={d.id}>
                  <td className="mono strong">{d.id}</td>
                  <td className="strong">{d.project}</td>
                  <td><code>{d.commit}</code></td>
                  <td>{d.trigger}</td>
                  <td>{d.time}</td>
                  <td>{d.duration}</td>
                  <td><Status value={d.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {filtered.length === 0 && (
          <div className="empty-state">
            No deployments match this filter.
          </div>
        )}
      </div>
    </>
  )
}

function DownloadIcon() {
  return <ArrowDownRight size={15} />
}

function SettingsPage() {
  const { notify, user, displayName, setDisplayName } = useStore()

  const [name, setName] = useState(displayName)
  const [email] = useState(user)

  return (
    <>
      <PageHeading
        eyebrow="PREFERENCES"
        title="Settings"
        description="Manage your profile and workspace preferences."
      />

      <div className="settings-layout">
        <aside className="settings-nav">
          <button className="active">
            <Settings size={16} /> General
          </button>

          <button
            onClick={() => notify('Security settings will be added with authentication.')}
          >
            <ShieldCheck size={16} /> Security
          </button>

          <button
            onClick={() => notify('Integrations will be added in later phases.')}
          >
            <GitBranch size={16} /> Integrations
          </button>
        </aside>

        <div className="panel settings-panel">
          <div className="panel-header">
            <div>
              <h3>Profile information</h3>
              <p>Update the details associated with your account.</p>
            </div>
          </div>

          <div className="settings-avatar-row">
            <div className="profile-avatar large-avatar">
              {initialsFromName(name)}
            </div>

            <div>
              <b>Profile photo</b>
              <small>
                Initials are used until you add a profile image.
              </small>
            </div>
          </div>

          <label className="field-label">
            Full name
            <input
              className="field"
              value={name}
              onChange={e => setName(e.target.value)}
            />
          </label>

          <label className="field-label">
            Email address
            <input
              className="field"
              value={email}
              readOnly
            />
            <small className="field-hint">
              Your sign-in email. Email changes will be supported
              with account management in the backend phase.
            </small>
          </label>

          <div className="settings-divider" />

          <div className="panel-header">
            <div>
              <h3>Workspace preferences</h3>
              <p>Basic settings for your DeployFlow workspace.</p>
            </div>
          </div>

          <div className="preference-row">
            <div>
              <b>Deployment notifications</b>
              <small>
                Show a notification when a deployment finishes.
              </small>
            </div>
            <Toggle />
          </div>

          <div className="preference-row">
            <div>
              <b>Product updates</b>
              <small>
                Receive occasional updates about new features.
              </small>
            </div>
            <Toggle defaultOn={false} />
          </div>

          <div className="settings-save">
            <Button
              onClick={() => {
                const cleanName = name.trim() || nameFromEmail(user)

                setName(cleanName)
                setDisplayName(cleanName)

                localStorage.setItem(
                  'deployflow-profile-name',
                  cleanName
                )

                notify('Profile name updated for this demo session.')
              }}
            >
              Save changes
            </Button>
          </div>
        </div>
      </div>
    </>
  )
}

function Toggle({ defaultOn = true }) {
  const [on, setOn] = useState(defaultOn)

  return (
    <button
      className={`toggle ${on ? 'on' : ''}`}
      onClick={() => setOn(!on)}
      aria-label="Toggle preference"
    >
      <i />
    </button>
  )
}

function AuthPage({ mode }) {
  const { setUser, notify, user, setDisplayName } = useStore()
  const navigate = useNavigate()

  const [show, setShow] = useState(false)
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  if (user) return <Navigate to="/" replace />

  const submit = async e => {
    e.preventDefault()
    setError('')

    const normalizedEmail = email.trim().toLowerCase()

    if (!normalizedEmail || !password) {
      setError('Enter your email address and password.')
      return
    }

    if (mode === 'register') {
      const normalizedName = fullName.trim().replace(/\s+/g, ' ')

      if (!normalizedName) {
        setError('Enter your full name.')
        return
      }

      if (password !== confirmPassword) {
        setError('Passwords do not match.')
        return
      }

      if (password.length < 8) {
        setError('Use a password with at least 8 characters.')
        return
      }
    }

    setLoading(true)

    try {
      const response = await fetch(
        `${API_BASE}/api/auth/${mode === 'register' ? 'register' : 'login'}`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify(
            mode === 'register'
              ? {
                  fullName: fullName.trim(),
                  email: normalizedEmail,
                  password
                }
              : {
                  email: normalizedEmail,
                  password
                }
          )
        }
      )

      const data = await response.json().catch(() => ({}))

      if (!response.ok) {
        throw new Error(
          data.message ||
          (response.status === 409
            ? 'Email already registered'
            : 'Unable to authenticate. Check your details.')
        )
      }

      localStorage.setItem('deployflow-token', data.token)
      localStorage.setItem('deployflow-user', data.email)
      localStorage.setItem('deployflow-profile-name', data.fullName)

      setDisplayName(data.fullName)
      setUser(data.email)

      notify(
        mode === 'register'
          ? 'Account created successfully!'
          : 'Welcome back!'
      )

      navigate('/')
    } catch (err) {
      const message = err.message === 'Failed to fetch'
        ? 'Cannot reach DeployFlow API. Make sure backend and PostgreSQL are running on port 9090.'
        : err.message

      setError(message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-layout">
      <div className="auth-left">
        <div className="auth-brand">
          <div className="brand-mark">
            <Command size={19} />
          </div>
          <span>deployflow</span>
        </div>

        <div className="auth-left-content">
          <div className="auth-kicker">
            <span /> SHIP WITH CONFIDENCE
          </div>

          <h1>
            Your next release<br />
            starts <em>here.</em>
          </h1>

          <p>
            One workspace for your code, your infrastructure,
            and every deployment in between.
          </p>

          <div className="auth-mini-card">
            <div className="mini-card-head">
              <span>
                <span className="online-dot" /> DEPLOYMENT WORKSPACE
              </span>
              <span>your projects</span>
            </div>

            <div className="mini-progress">
              <i /><i /><i /><i />
            </div>
          </div>
        </div>

        <div className="auth-left-footer">
          © 2026 DeployFlow
        </div>
      </div>

      <div className="auth-right">
        <div className="auth-form-wrap">
          <div className="auth-form-heading">
            <div className="eyebrow">
              {mode === 'register' ? 'GET STARTED' : 'WELCOME BACK'}
            </div>

            <h2>
              {mode === 'register'
                ? 'Create your account'
                : 'Sign in to DeployFlow'}
            </h2>

            <p>
              {mode === 'register'
                ? 'Create your workspace and start deploying.'
                : 'Enter your details to access your workspace.'}
            </p>
          </div>

          <form className="auth-form" onSubmit={submit}>
            {mode === 'register' && (
              <label className="field-label">
                Full name
                <input
                  className="field"
                  value={fullName}
                  onChange={e => setFullName(e.target.value)}
                  placeholder="Your full name"
                  autoComplete="name"
                  required
                />
              </label>
            )}

            <label className="field-label">
              Email address
              <input
                className="field"
                type="email"
                value={email}
                onChange={e => setEmail(e.target.value)}
                placeholder="you@example.com"
                autoComplete="email"
                required
              />
            </label>

            <label className="field-label">
              Password

              <div className="password-wrap">
                <input
                  className="field"
                  type={show ? 'text' : 'password'}
                  value={password}
                  onChange={e => setPassword(e.target.value)}
                  placeholder="At least 8 characters"
                  autoComplete={
                    mode === 'register'
                      ? 'new-password'
                      : 'current-password'
                  }
                  required
                />

                <button
                  type="button"
                  className="password-toggle"
                  onClick={() => setShow(!show)}
                >
                  {show
                    ? <EyeOff size={16} />
                    : <Eye size={16} />}
                </button>
              </div>
            </label>

            {mode === 'register' && (
              <label className="field-label">
                Confirm password
                <input
                  className="field"
                  type="password"
                  value={confirmPassword}
                  onChange={e => setConfirmPassword(e.target.value)}
                  placeholder="Re-enter your password"
                  autoComplete="new-password"
                  required
                />
              </label>
            )}

            {error && (
              <div className="auth-error" role="alert">
                {error}
              </div>
            )}

            <button
              className="btn btn-primary auth-submit"
              type="submit"
              disabled={loading}
            >
              {loading
                ? 'Please wait...'
                : mode === 'register'
                  ? 'Create account'
                  : 'Sign in'}

              <ArrowRight size={15} />
            </button>
          </form>

          <div className="auth-switch">
            {mode === 'register'
              ? 'Already have an account?'
              : 'New to DeployFlow?'}
            {' '}

            <button
              onClick={() => navigate(
                mode === 'register' ? '/login' : '/register'
              )}
            >
              {mode === 'register'
                ? 'Sign in'
                : 'Create an account'}
            </button>
          </div>

          <div className="auth-security">
            <ShieldCheck size={15} />
            Your account is secured with server-side password hashing.
          </div>
        </div>
      </div>
    </div>
  )
}

export default App
